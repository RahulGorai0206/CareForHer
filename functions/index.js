"use strict";

const crypto = require("node:crypto");
const admin = require("firebase-admin");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onDocumentCreated, onDocumentWritten } = require("firebase-functions/v2/firestore");

admin.initializeApp();

const db = admin.firestore();
const messaging = admin.messaging();
const codeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

function requireUid(request) {
  const uid = request.auth && request.auth.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in first.");
  }
  return uid;
}

function makeCode() {
  let code = "";
  for (let i = 0; i < 6; i += 1) {
    code += codeAlphabet[crypto.randomInt(codeAlphabet.length)];
  }
  return code;
}

exports.createPairingCode = onCall(async (request) => {
  const uid = requireUid(request);
  const reconnect = request.data && request.data.reconnect;
  let coupleId;
  let coupleRef;
  const now = admin.firestore.FieldValue.serverTimestamp();
  const expiresAt = admin.firestore.Timestamp.fromMillis(Date.now() + 24 * 60 * 60 * 1000);

  if (reconnect) {
    const userSnapshot = await db.collection("users").doc(uid).get();
    const prev = userSnapshot.get("previousCoupleId");
    if (prev) {
      const prevRef = db.collection("couples").doc(prev);
      const prevSnap = await prevRef.get();
      if (prevSnap.exists) {
        coupleId = prev;
        coupleRef = prevRef;
      }
    }
  }

  let hasExistingSolo = false;
  if (!coupleId) {
    const soloRef = db.collection("couples").doc(`solo_${uid}`);
    const soloSnap = await soloRef.get();
    if (soloSnap.exists) {
      coupleId = soloRef.id;
      coupleRef = soloRef;
      hasExistingSolo = true;
    } else {
      coupleRef = db.collection("couples").doc();
      coupleId = coupleRef.id;
    }
  }

  const code = makeCode();

  await db.runTransaction(async (transaction) => {
    if (reconnect && coupleId) {
      transaction.update(coupleRef, {
        partnerUid: uid,
        mode: "pairing_pending",
        updatedAt: now
      });
    } else if (hasExistingSolo) {
      transaction.update(coupleRef, {
        mode: "pairing_pending",
        updatedAt: now
      });
    } else {
      transaction.set(coupleRef, {
        patientUid: null,
        partnerUid: uid,
        memberUids: [uid],
        mode: "pairing_pending",
        createdAt: now,
        updatedAt: now
      });
    }

    transaction.set(db.collection("pairing_codes").doc(code), {
      code,
      coupleId: coupleRef.id,
      partnerUid: uid,
      claimedBy: null,
      expiresAt,
      createdAt: now
    });

    transaction.update(db.collection("users").doc(uid), {
      coupleId: coupleRef.id,
      previousCoupleId: admin.firestore.FieldValue.delete(),
      updatedAt: now
    });
  });

  return { code, coupleId: coupleRef.id, role: "Partner", isPaired: false };
});

exports.joinPairingCode = onCall(async (request) => {
  const uid = requireUid(request);
  const code = String((request.data && request.data.code) || "").trim().toUpperCase();
  if (!/^[A-Z2-9]{6}$/.test(code)) {
    throw new HttpsError("invalid-argument", "Enter the 6-character pairing code.");
  }

  const codeRef = db.collection("pairing_codes").doc(code);
  const result = await db.runTransaction(async (transaction) => {
    const codeSnapshot = await transaction.get(codeRef);
    if (!codeSnapshot.exists) {
      throw new HttpsError("not-found", "Pairing code not found.");
    }

    const data = codeSnapshot.data();
    if (data.expiresAt && data.expiresAt.toMillis() < Date.now()) {
      throw new HttpsError("deadline-exceeded", "Pairing code expired.");
    }
    if (data.partnerUid === uid) {
      throw new HttpsError("failed-precondition", "Use this code on the patient's device.");
    }
    if (data.claimedBy && data.claimedBy !== uid) {
      throw new HttpsError("already-exists", "Pairing code was already used.");
    }

    const coupleRef = db.collection("couples").doc(data.coupleId);
    transaction.update(coupleRef, {
      patientUid: uid,
      memberUids: admin.firestore.FieldValue.arrayUnion(uid),
      mode: "paired",
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
    transaction.update(codeRef, {
      claimedBy: uid,
      claimedAt: admin.firestore.FieldValue.serverTimestamp()
    });

    return { coupleId: data.coupleId, role: "Patient", isPaired: true };
  });

  return result;
});

exports.sendBuzzNotification = onDocumentCreated("couples/{coupleId}/interactions/{interactionId}", async (event) => {
  const interaction = event.data && event.data.data();
  if (!interaction || interaction.type !== "buzz") return;

  console.log(`Processing buzz from ${interaction.senderUid} in couple ${event.params.coupleId}`);

  const coupleRef = db.collection("couples").doc(event.params.coupleId);
  const coupleSnapshot = await coupleRef.get();
  const coupleData = coupleSnapshot.data();
  if (!coupleData || !coupleData.memberUids) {
    console.error("Couple data or memberUids missing");
    return;
  }

  const senderUid = interaction.senderUid;
  const targetUid = coupleData.memberUids.find((uid) => uid !== senderUid);
  if (!targetUid) {
    console.warn("No target UID found in members list");
    return;
  }

  const [senderSnapshot, targetSnapshot] = await Promise.all([
    db.collection("users").doc(senderUid).get(),
    db.collection("users").doc(targetUid).get()
  ]);

  const senderName = senderSnapshot.get("name") || "Partner";
  const token = targetSnapshot.get("fcmToken");
  if (!token) {
    console.error(`No FCM token for target user ${targetUid}`);
    return;
  }

  const targetTask = String(interaction.targetTask || "");
  const body = targetTask 
    ? `Your Partner ${senderName} gently reminds you to complete: ${targetTask}`
    : `Your Partner ${senderName} is telling you to complete the checklist`;

  try {
    await messaging.send({
      token,
      notification: {
        title: "Care for Her",
        body
      },
      data: {
        type: "buzz",
        title: "Care for Her",
        body,
        targetTask
      },
      android: {
        priority: "high",
        notification: {
          channelId: "partner_buzzes",
          notificationPriority: "PRIORITY_HIGH",
          defaultVibrateTimings: false,
          vibrateTimingsMillis: [0, 200, 100, 200, 100, 500]
        }
      }
    });
    console.log(`Successfully sent buzz notification to ${targetUid}`);
  } catch (error) {
    console.error("Error sending FCM message:", error);
  }
});

exports.sendLoveNoteNotification = onDocumentCreated("couples/{coupleId}/love_notes/{noteId}", async (event) => {
  const note = event.data && event.data.data();
  if (!note) return;

  const coupleSnapshot = await db.collection("couples").doc(event.params.coupleId).get();
  const fromRole = String(note.fromRole || "");
  const targetUid = fromRole === "Patient" ? coupleSnapshot.get("partnerUid") : coupleSnapshot.get("patientUid");
  if (!targetUid) return;

  const userSnapshot = await db.collection("users").doc(targetUid).get();
  const token = userSnapshot.get("fcmToken");
  if (!token) return;

  const body = String(note.message || "A care note arrived.").slice(0, 160);
  await messaging.send({
    token,
    notification: {
      title: "Care for Her",
      body
    },
    data: {
      type: "love_note",
      title: "Care for Her",
      body
    },
    android: {
      priority: "high",
      notification: {
        channelId: "partner_buzzes",
        notificationPriority: "PRIORITY_HIGH",
        defaultVibrateTimings: false,
        vibrateTimingsMillis: [0, 120, 80, 240]
      }
    }
  });
});

exports.updateStats = onDocumentWritten("couples/{coupleId}/daily_logs/{date}", async (event) => {
  const coupleId = event.params.coupleId;
  const logsSnapshot = await db.collection("couples")
    .doc(coupleId)
    .collection("daily_logs")
    .orderBy("date", "desc")
    .limit(30)
    .get();

  const logs = logsSnapshot.docs.map((doc) => doc.data());
  const medicationTaken = logs.reduce((sum, log) => {
    const ids = String(log.completedMedicineIds || "").split(",").filter(Boolean);
    return sum + ids.length + (log.morningMedicine ? 1 : 0) + (log.eveningMedicine ? 1 : 0);
  }, 0);
  const medicationTotal = logs.reduce((sum, log) => {
    const ids = String(log.completedMedicineIds || "").split(",").filter(Boolean);
    return sum + Math.max(ids.length, 2);
  }, 0);
  const movementDone = logs.filter((log) => log.movement).length;
  const dietDone = logs.filter((log) => log.balancedMeals).length;
  const totalTasks = logs.length * 4;
  const completedTasks = logs.reduce((sum, log) => {
    return sum +
      (log.morningMedicine ? 1 : 0) +
      (log.eveningMedicine ? 1 : 0) +
      String(log.completedMedicineIds || "").split(",").filter(Boolean).length +
      (log.movement ? 1 : 0) +
      (log.balancedMeals ? 1 : 0);
  }, 0);

  await db.collection("couples").doc(coupleId).collection("statistics").doc("current").set({
    daysCounted: logs.length,
    medicationAdherence: medicationTotal === 0 ? 0 : medicationTaken / medicationTotal,
    movementAdherence: logs.length === 0 ? 0 : movementDone / logs.length,
    dietAdherence: logs.length === 0 ? 0 : dietDone / logs.length,
    overallAdherence: totalTasks === 0 ? 0 : completedTasks / totalTasks,
    updatedAt: admin.firestore.FieldValue.serverTimestamp()
  }, { merge: true });
});

exports.deleteAllData = onCall(async (request) => {
  const uid = requireUid(request);
  const userSnapshot = await db.collection("users").doc(uid).get();
  const coupleId = userSnapshot.get("coupleId");

  if (!coupleId) {
    throw new HttpsError("not-found", "No couple data found to delete.");
  }

  const coupleRef = db.collection("couples").doc(coupleId);
  const coupleSnapshot = await coupleRef.get();
  
  if (!coupleSnapshot.exists) {
    throw new HttpsError("not-found", "Couple data already deleted.");
  }

  const memberUids = coupleSnapshot.get("memberUids") || [];
  
  // Helper to delete a collection
  async function deleteCollection(collectionRef) {
    const batch = db.batch();
    const snapshot = await collectionRef.get();
    snapshot.docs.forEach((doc) => {
      batch.delete(doc.ref);
    });
    if (snapshot.size > 0) {
      await batch.commit();
    }
  }

  // Delete subcollections (limited to the collections we use)
  await Promise.all([
    deleteCollection(coupleRef.collection("daily_logs")),
    deleteCollection(coupleRef.collection("cycle_logs")),
    deleteCollection(coupleRef.collection("love_notes")),
    deleteCollection(coupleRef.collection("medicine_schedules")),
    deleteCollection(coupleRef.collection("interactions")),
    deleteCollection(coupleRef.collection("statistics"))
  ]);

  // Unpair members and delete the couple document
  const batch = db.batch();
  for (const memberUid of memberUids) {
    batch.update(db.collection("users").doc(memberUid), {
      coupleId: null,
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
  }
  batch.delete(coupleRef);
  await batch.commit();

  return { success: true };
});

exports.unpairCouple = onCall(async (request) => {
  const uid = requireUid(request);
  const userSnapshot = await db.collection("users").doc(uid).get();
  const coupleId = userSnapshot.get("coupleId");

  if (!coupleId) {
    return { success: true };
  }

  const coupleRef = db.collection("couples").doc(coupleId);
  const coupleSnapshot = await coupleRef.get();
  
  if (coupleSnapshot.exists) {
    const memberUids = coupleSnapshot.get("memberUids") || [];
    const batch = db.batch();
    for (const memberUid of memberUids) {
      batch.update(db.collection("users").doc(memberUid), {
        coupleId: null,
        previousCoupleId: coupleId,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      });
    }
    await batch.commit();
  } else {
    await db.collection("users").doc(uid).update({
      coupleId: null,
      previousCoupleId: coupleId,
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
  }

  return { success: true };
});
