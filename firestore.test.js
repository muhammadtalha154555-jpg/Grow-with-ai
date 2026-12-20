const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_viralgrow";
const BOB_UID = "bob_viralgrow";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .doc("acc_1")
      .set({
        userId: ALICE_UID,
        username: "@testcreator",
        displayName: "Test Creator",
        niche: "Tech",
        connectionStatus: "UNVERIFIED",
        dataSource: "NONE",
        followersCount: 0,
        followingCount: 0,
        totalLikes: 0,
        totalViews: 0,
        totalComments: 0,
        engagementRate: 0,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create and partially update profile; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Creator",
      preferredLanguage: "ROMAN_URDU",
      demoModeEnabled: true,
      remindersEnabled: true,
      weeklyReportEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "URDU",
      demoModeEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("TikTok account: allows UNVERIFIED/PENDING_OAUTH, rejects forged CONNECTED status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .doc("acc_unverified")
      .set({
        userId: ALICE_UID,
        username: "@lahore_foodie",
        displayName: "Lahore Foodie",
        niche: "Food & Cooking",
        bio: "Street food reviews in Roman Urdu",
        connectionStatus: "UNVERIFIED",
        dataSource: "NONE",
        followersCount: 0,
        followingCount: 0,
        totalLikes: 0,
        totalViews: 0,
        totalComments: 0,
        engagementRate: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Forged CONNECTED status must be rejected by rules
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .doc("acc_forged")
      .set({
        userId: ALICE_UID,
        username: "@fake_oauth",
        displayName: "Fake OAuth",
        niche: "Tech",
        connectionStatus: "CONNECTED",
        dataSource: "AUTHORIZED_API",
        followersCount: 50000,
        followingCount: 10,
        totalLikes: 100000,
        totalViews: 500000,
        totalComments: 2000,
        engagementRate: 12.5,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Extra @DocumentId `id` field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .doc("acc_with_id")
      .set({
        id: "acc_with_id",
        userId: ALICE_UID,
        username: "@withid",
        displayName: "With ID",
        niche: "Tech",
        connectionStatus: "UNVERIFIED",
        dataSource: "NONE",
        followersCount: 0,
        followingCount: 0,
        totalLikes: 0,
        totalViews: 0,
        totalComments: 0,
        engagementRate: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tiktok_accounts")
      .get()
  );
});

test("Content items, AI outputs, and notifications enforce ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_items")
      .doc("post_1")
      .set({
        userId: ALICE_UID,
        accountId: "acc_1",
        accountUsername: "@lahore_foodie",
        title: "Top 3 Biryani Spots Hook",
        hook: "Yeh 3 biryani spots Lahore ke log miss kar rahe hain!",
        caption: "Full review below — kaunsi try karoge?",
        hashtags: ["#LahoreFood", "#BiryaniLovers", "#TikTokPakistan"],
        language: "ROMAN_URDU",
        status: "SCHEDULED",
        scheduledDateIso: "2026-12-21",
        scheduledTimeLabel: "8:00 PM PKT",
        reminderEnabled: true,
        niche: "Food & Cooking",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_items")
      .doc("post_1")
      .update({
        status: "REMINDED",
        reminderEnabled: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_outputs")
      .doc("out_1")
      .set({
        userId: ALICE_UID,
        accountId: "acc_1",
        accountUsername: "@lahore_foodie",
        toolType: "VIDEO_IDEAS",
        language: "ENGLISH",
        promptSummary: "Food niche ideas",
        resultText: "1. 60-second street food taste challenge...",
        modelName: "gemini-4-hydrogen",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        title: "Posting Reminder",
        message: "Your scheduled video draft is ready to post.",
        category: "REMINDER",
        read: false,
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        read: true,
      })
  );

  // Bob cannot list or delete Alice's subcollections
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_items")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_outputs")
      .doc("out_1")
      .delete()
  );
});
