const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_reza_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write game progress or chapter stats", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chapter_stats").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").set({
      userId: ALICE_UID,
      highestUnlockedChapter: 1,
      currentChapter: 1,
      totalDeaths: 0,
      completedChapters: [],
      endingUnlocked: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid GameProgress create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").set({
      userId: ALICE_UID,
      highestUnlockedChapter: 1,
      currentChapter: 1,
      totalDeaths: 0,
      completedChapters: [],
      endingUnlocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").update({
      highestUnlockedChapter: 2,
      currentChapter: 2,
      totalDeaths: 3,
      completedChapters: [1],
      endingUnlocked: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject chapter out of bounds (> 20)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").update({
      highestUnlockedChapter: 21,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("progress").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Authenticated owner: valid ChapterStat create, update, and list succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").doc("ch_4").set({
      userId: ALICE_UID,
      chapterNumber: 4,
      completed: true,
      bestTimeMs: 42500,
      deaths: 2,
      whisperHeard: "Do not trust the brass bell, child.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").doc("ch_4").update({
      bestTimeMs: 39000,
      deaths: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").doc("ch_5").set({
      id: "ch_5",
      userId: ALICE_UID,
      chapterNumber: 5,
      completed: false,
      bestTimeMs: 0,
      deaths: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").doc("ch_6").set({
      userId: ALICE_UID,
      chapterNumber: 6,
      completed: false,
      bestTimeMs: 0,
      deaths: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's progression", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("profile").doc("progress").set({
      userId: BOB_UID,
      highestUnlockedChapter: 5,
      currentChapter: 5,
      totalDeaths: 10,
      completedChapters: [1, 2, 3, 4],
      endingUnlocked: false,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("profile").doc("progress").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chapter_stats").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("profile").doc("progress").update({
      totalDeaths: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
