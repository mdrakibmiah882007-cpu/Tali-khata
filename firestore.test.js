const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_123";
const BOB_UID = "bob_shop_456";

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

test("Unauthenticated users cannot read or write any Tali Khata collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("parties").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("parties").doc("p1").set({
      userId: ALICE_UID,
      name: "রহিম",
      partyType: "CUSTOMER",
      balance: 0,
      transactionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cash_entries").get()
  );
});

test("Cross-user access is strictly denied across profile, parties, transactions, cashbox", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      businessName: "বব স্টোর",
      openingCash: 1000,
      useBengaliDigits: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("parties").doc("p1").set({
      userId: BOB_UID,
      name: "করিম",
      partyType: "CUSTOMER",
      balance: 500,
      transactionCount: 1,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("cash_entries").doc("c1").set({
      userId: BOB_UID,
      cashType: "CASH_IN",
      amount: 300,
      category: "নগদ বিক্রি",
      entryDateMillis: Date.now() - 5000,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("parties").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("parties").doc("p1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cash_entries").get()
  );
});

test("Owner can create and update BusinessProfile and rejects ghost fields or future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const nowSafe = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      businessName: "মায়ের দোয়া স্টোর",
      ownerName: "রাকিব মিয়া",
      phone: "01711000000",
      openingCash: 5000,
      useBengaliDigits: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      businessName: "নিউ মায়ের দোয়া স্টোর",
      updatedAt: nowSafe,
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: nowSafe,
      updatedAt: nowSafe,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowSafe,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      businessName: "Test",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());
});

test("Owner can manage parties and rejects @DocumentId 'id' key or invalid partyType", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const nowSafe = new Date(Date.now() - 1000);

  // Valid empty list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").get()
  );

  // Create customer party
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_1").set({
      userId: ALICE_UID,
      name: "আব্দুল করিম",
      phone: "01812345678",
      partyType: "CUSTOMER",
      balance: 0,
      transactionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject including "id" field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_bad_id").set({
      id: "party_bad_id",
      userId: ALICE_UID,
      name: "Invalid ID",
      partyType: "CUSTOMER",
      balance: 0,
      transactionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid partyType enum casing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_bad_type").set({
      userId: ALICE_UID,
      name: "Bad Type",
      partyType: "customer",
      balance: 0,
      transactionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Update metadata fields allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_1").update({
      name: "আব্দুল করিম মিয়া",
      address: "মিরপুর ১০, ঢাকা",
      updatedAt: nowSafe,
    })
  );

  // Update balance stats allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("party_1").update({
      balance: 1250.5,
      transactionCount: 1,
      lastTransactionAt: nowSafe,
      updatedAt: nowSafe,
    })
  );
});

test("Ledger transactions require existing parent party and reject negative amounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const nowSafe = new Date(Date.now() - 1000);

  // Reject orphan transaction when party does not exist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_orphan").set({
      userId: ALICE_UID,
      partyId: "missing_party",
      partyName: "ঘোস্ট",
      partyType: "CUSTOMER",
      direction: "GIVEN",
      amount: 500,
      entryDateMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Create parent party first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("p1").set({
      userId: ALICE_UID,
      name: "সুমন ট্রেডার্স",
      partyType: "SUPPLIER",
      balance: 0,
      transactionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid transaction succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      partyId: "p1",
      partyName: "সুমন ট্রেডার্স",
      partyType: "SUPPLIER",
      direction: "RECEIVED",
      amount: 2500,
      note: "তেল ২ কার্টন বাকি",
      entryDateMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject zero or negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_neg").set({
      userId: ALICE_UID,
      partyId: "p1",
      partyName: "সুমন ট্রেডার্স",
      partyType: "SUPPLIER",
      direction: "GIVEN",
      amount: -100,
      entryDateMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Update mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 2600,
      note: "সংশোধিত হিসাব",
      updatedAt: nowSafe,
    })
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Cashbox entries validate cashType, positive amount, and allow owner CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const nowSafe = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cash_entries").doc("cash_1").set({
      userId: ALICE_UID,
      cashType: "CASH_IN",
      amount: 4500.0,
      category: "নগদ বিক্রি",
      note: "সকালের বিক্রি",
      entryDateMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cash_entries").doc("cash_bad").set({
      userId: ALICE_UID,
      cashType: "INVALID",
      amount: 500,
      category: "খরচ",
      entryDateMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cash_entries").doc("cash_1").update({
      amount: 4800.0,
      category: "নগদ বিক্রি",
      updatedAt: nowSafe,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cash_entries").doc("cash_1").delete()
  );
});
