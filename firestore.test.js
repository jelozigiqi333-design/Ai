const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      title: "Hack",
      notes: "",
      dueLabel: "Today",
      completed: false,
      priority: "MEDIUM",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner create, partial update, cross-user denial, and shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      companionName: "Tohid AI",
      selectedCharacterId: "tohid",
      preferredModel: "gemini-4-hydrogen",
      voicePitch: 1.0,
      voiceSpeed: 1.0,
      voiceEnabled: true,
      edgeGlowEnabled: true,
      cameraPillEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCharacterId: "arpita",
      voicePitch: 1.15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject list on /users
  await assertFails(aliceDb.collection("users").get());
});

test("Messages: owner create/list/delete succeed; update and @DocumentId id field fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Hello Tohid!",
      characterId: "tohid",
      hasImage: false,
      modelUsed: "user-input",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").orderBy("createdAt").get()
  );

  // Reject message update (immutable)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  // Reject extra 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      id: "msg_2",
      userId: ALICE_UID,
      role: "model",
      text: "Hi!",
      characterId: "tohid",
      hasImage: false,
      modelUsed: "gemini-4-hydrogen",
      createdAt: created,
    })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
});

test("Reminders, BazarItems, and Loans: owner CRUD & validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Reminder create & toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      title: "Call Mom",
      notes: "Evening catch-up",
      dueLabel: "Today, 7:00 PM",
      completed: false,
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      completed: true,
      updatedAt: updated,
    })
  );

  // Reject createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // BazarItem create & negative cost rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bazar_items").doc("baz_1").set({
      userId: ALICE_UID,
      itemName: "Basmati Rice",
      quantityLabel: "5 kg",
      cost: 420.0,
      buyerName: "Alice",
      category: "GROCERIES",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bazar_items").doc("baz_2").set({
      userId: ALICE_UID,
      itemName: "Invalid",
      quantityLabel: "1 kg",
      cost: -10.0,
      buyerName: "Alice",
      category: "GROCERIES",
      createdAt: created,
      updatedAt: created,
    })
  );

  // LoanEntry create, settle update, future timestamp rejection & cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").set({
      userId: ALICE_UID,
      personName: "Shawon",
      amount: 1500.0,
      direction: "LENT",
      note: "Dinner split",
      settled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").update({
      settled: true,
      updatedAt: updated,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_2").set({
      userId: ALICE_UID,
      personName: "Future",
      amount: 100.0,
      direction: "BORROWED",
      note: "",
      settled: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loans").get()
  );
});
