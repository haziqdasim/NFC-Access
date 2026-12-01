const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vault_123";
const BOB_UID = "bob_vault_456";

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

function validKeyPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    name: "Main Entrance",
    doorLocation: "HQ Lobby Door 1",
    nfcUid: "04A38B2C914E80",
    techType: "ISO-DEP",
    category: "OFFICE",
    accentColor: "EMERALD",
    active: true,
    biometricRequired: true,
    defaultKey: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLogPayload(uid, overrides = {}) {
  return {
    userId: uid,
    keyId: "key_main_1",
    keyName: "Main Entrance",
    doorLocation: "HQ Lobby Door 1",
    nfcUid: "04A38B2C914E80",
    eventType: "CARD_TAP_USE",
    status: "GRANTED",
    detail: "Biometric verified & NFC card matched",
    createdAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write keys or access_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/keys`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/access_logs`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/keys`)
      .doc("key_1")
      .set(validKeyPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/access_logs`)
      .doc("log_1")
      .set(validLogPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, read, partially update, and delete digital keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const keysCol = aliceDb.collection(`users/${ALICE_UID}/keys`);

  // Empty list query succeeds without undefined existing() errors
  await assertSucceeds(keysCol.get());

  // Create key without @DocumentId 'id' field
  await assertSucceeds(keysCol.doc("key_1").set(validKeyPayload(ALICE_UID, { notes: "Front desk fob" })));

  // List & get succeed
  await assertSucceeds(keysCol.get());
  await assertSucceeds(keysCol.doc("key_1").get());

  // Partial update: edit details
  await assertSucceeds(
    keysCol.doc("key_1").update({
      name: "Suite 402 Door",
      biometricRequired: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: record lastUsedAt
  await assertSucceeds(
    keysCol.doc("key_1").update({
      lastUsedAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Partial update: toggle active
  await assertSucceeds(
    keysCol.doc("key_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    keysCol.doc("key_2").set(validKeyPayload(ALICE_UID, { id: "key_2" }))
  );

  // Reject immutable createdAt mutation
  await assertFails(
    keysCol.doc("key_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid enum or oversized name
  await assertFails(
    keysCol.doc("key_3").set(validKeyPayload(ALICE_UID, { category: "INVALID" }))
  );
  await assertFails(
    keysCol.doc("key_4").set(validKeyPayload(ALICE_UID, { name: "x".repeat(51) }))
  );

  // Reject future timestamp
  await assertFails(
    keysCol.doc("key_5").set(
      validKeyPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Delete succeeds
  await assertSucceeds(keysCol.doc("key_1").delete());
});

test("Authenticated owner can create, query, and delete append-only access_logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logsCol = aliceDb.collection(`users/${ALICE_UID}/access_logs`);

  await assertSucceeds(logsCol.orderBy("createdAt", "desc").limit(50).get());
  await assertSucceeds(logsCol.doc("log_1").set(validLogPayload(ALICE_UID)));

  // Updates to audit logs must be rejected
  await assertFails(
    logsCol.doc("log_1").update({
      status: "DENIED",
    })
  );

  // Delete (clear log) succeeds
  await assertSucceeds(logsCol.doc("log_1").delete());
});

test("Cross-user isolation prevents Bob from reading or modifying Alice's keys and logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection(`users/${ALICE_UID}/keys`)
      .doc("alice_key")
      .set(validKeyPayload(ALICE_UID));
    await adminDb
      .collection(`users/${ALICE_UID}/access_logs`)
      .doc("alice_log")
      .set(validLogPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/keys`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/keys`).doc("alice_key").get());
  await assertFails(
    bobDb
      .collection(`users/${ALICE_UID}/keys`)
      .doc("alice_key")
      .update({ name: "Hijacked", updatedAt: new Date(Date.now() - 100) })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/keys`).doc("alice_key").delete());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/access_logs`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/access_logs`).doc("alice_log").delete());
});
