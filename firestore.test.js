const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_onik_001";
const OWNER_EMAIL = "onik28164@gmail.com";
const ALICE_UID = "alice_123";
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("system_config").doc("platform_flags").get());
  await assertFails(unauthDb.collection("audit_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").doc("m1").set({
      userId: ALICE_UID,
      category: "FACT",
      content: "Test",
      source: "Chat",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile isolation and privilege escalation guard", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Alice can create her own USER profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      status: "ACTIVE",
      preferredTheme: "DARK",
      preferredLanguage: "Auto-Detect",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-escalate role to ADMIN or OWNER
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot add herself to /admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can update her own allowed theme/language preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTheme: "LIGHT",
      preferredLanguage: "Bengali",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or list users (PII protection)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Email spoofing attack without email_verified fails for owner access", async () => {
  const spoofedDb = testEnv.authenticatedContext("attacker_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofedDb.collection("system_config").doc("platform_flags").set({
      updatedBy: "attacker_uid",
      defaultAiModel: "gemini-3.8-flash",
      defaultVoiceName: "Rachel",
      imageStudioEnabled: true,
      videoStudioEnabled: true,
      codingStudioEnabled: true,
      voiceStudioEnabled: true,
      deviceControlEnabled: true,
      maintenanceMode: false,
      emergencyStopped: false,
      maxRequestsPerMinute: 30,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified bootstrapped owner can manage system_config, admins, and read user list", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    ownerDb.collection("admins").doc(OWNER_UID).set({
      userId: OWNER_UID,
      email: OWNER_EMAIL,
      role: "OWNER",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("system_config").doc("platform_flags").set({
      updatedBy: OWNER_UID,
      defaultAiModel: "gemini-3.8-flash",
      defaultVoiceName: "Rachel",
      imageStudioEnabled: true,
      videoStudioEnabled: true,
      codingStudioEnabled: true,
      voiceStudioEnabled: true,
      deviceControlEnabled: true,
      maintenanceMode: false,
      emergencyStopped: false,
      maxRequestsPerMinute: 60,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in regular user can read platform_flags but cannot update it
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("system_config").doc("platform_flags").get());
  await assertFails(
    aliceDb.collection("system_config").doc("platform_flags").update({
      maintenanceMode: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User subcollections (todos, memories, workflows, backups) enforce ownership and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").set({
      userId: ALICE_UID,
      title: "Review audit report",
      priority: "HIGH",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("todos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").delete());

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Audit logs filtered query succeeds; unfiltered fails for non-admin
  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      actorEmail: "alice@example.com",
      eventType: "AI_USAGE",
      severity: "INFO",
      details: "Generated chat response",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("audit_logs").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("audit_logs").get());
});
