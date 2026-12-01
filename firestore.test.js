const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "أحمد العراقي",
    totalIstighfar: 100,
    totalSalawat: 33,
    totalTasbih: 233,
    currentStreak: 3,
    dailyGoal: 300,
    preferredSound: "feroza",
    ambientEnabled: true,
    reminderEnabled: true,
    reminderHour: 20,
    reminderMinute: 30,
    createdAt: now,
    updatedAt: now,
  };
}

function validDhikrPayload(uid, now) {
  return {
    userId: uid,
    title: "أستغفر الله ربي وأتوب إليه",
    subtitle: "الاستغفار اليومي • طلب المغفرة والرزق",
    category: "ISTIGHFAR",
    targetCount: 100,
    currentCount: 12,
    totalCompletedCount: 112,
    cyclesCompleted: 1,
    preset: true,
    sortOrder: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validDailyLogPayload(uid, dateKey, now) {
  return {
    userId: uid,
    dateKey,
    istighfarCount: 50,
    salawatCount: 33,
    totalCount: 120,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dhikr_items").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
});

test("Owner can create, read, and partially update user profile; rejects ghost fields & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalIstighfar: 150,
      totalTasbih: 283,
      preferredSound: "wood",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("Owner can create, list, and update dhikr_items; rejects @DocumentId id field & invalid category", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty list query succeeds on user subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_items").get()
  );

  // Create valid dhikr entry
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_items").doc("preset_istighfar")
      .set(validDhikrPayload(ALICE_UID, created))
  );

  // Partial update on tap
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_items").doc("preset_istighfar")
      .update({
        currentCount: 13,
        totalCompletedCount: 113,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_items").doc("bad_item")
      .set({
        id: "bad_item",
        ...validDhikrPayload(ALICE_UID, created),
      })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_items").doc("bad_cat")
      .set({
        ...validDhikrPayload(ALICE_UID, created),
        category: "UNKNOWN_CAT",
      })
  );
});

test("Owner can create, list, and update daily_logs; cross-user access is strictly denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-01")
      .set(validDailyLogPayload(ALICE_UID, "2026-12-01", created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-01")
      .update({
        istighfarCount: 80,
        totalCount: 150,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Bob cannot read or write Alice's profile, dhikr_items, or daily_logs
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dhikr_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-01")
      .update({ totalCount: 999, updatedAt: new Date(Date.now() - 500) })
  );
});
