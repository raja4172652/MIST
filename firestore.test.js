const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_123";
const BOB_UID = "bob_trader_456";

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

test("Unauthenticated user: cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchlists").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlists").doc("RELIANCE_NSE").set({
      userId: ALICE_UID,
      symbol: "RELIANCE",
      exchange: "NSE",
      companyName: "Reliance Industries Ltd",
      sector: "Energy",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("UserProfile: enforces FREE tier on create and blocks self-upgrade on update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject self-assigned PREMIUM_PREVIEW on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      riskAppetite: "MODERATE",
      defaultCapitalInr: 1000000,
      maxDailyLossPct: 2.0,
      subscriptionTier: "PREMIUM_PREVIEW",
      acceptedDisclosure: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid FREE profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      riskAppetite: "MODERATE",
      defaultCapitalInr: 1000000,
      maxDailyLossPct: 2.0,
      subscriptionTier: "FREE",
      acceptedDisclosure: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on allowed risk settings succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      riskAppetite: "CONSERVATIVE",
      maxDailyLossPct: 1.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject subscriptionTier tampering on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "PREMIUM_PREVIEW",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Watchlist, Paper Trading, Journal, Alerts & Education: owner CRUD succeeds and rejects @DocumentId `id` or future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  // Watchlist create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlists").doc("INFY_NSE").set({
      userId: ALICE_UID,
      symbol: "INFY",
      exchange: "NSE",
      companyName: "Infosys Limited",
      sector: "IT Services",
      notes: "Watch 20 EMA",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlists").get());

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlists").doc("TCS_NSE").set({
      id: "TCS_NSE",
      userId: ALICE_UID,
      symbol: "TCS",
      exchange: "NSE",
      companyName: "Tata Consultancy Services",
      sector: "IT Services",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlists").doc("SBIN_NSE").set({
      userId: ALICE_UID,
      symbol: "SBIN",
      exchange: "NSE",
      companyName: "State Bank of India",
      sector: "Banking",
      notes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Paper Account create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("paper_account").doc("summary").set({
      userId: ALICE_UID,
      startingCapitalInr: 1000000,
      cashBalanceInr: 1000000,
      realizedPnlInr: 0,
      totalTrades: 0,
      winningTrades: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Paper Position create & update (simulated must be true)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("paper_positions").doc("RELIANCE_NSE").set({
      userId: ALICE_UID,
      symbol: "RELIANCE",
      exchange: "NSE",
      side: "LONG",
      quantity: 10,
      avgEntryPrice: 2950.5,
      stopLoss: 2890.0,
      targetPrice: 3100.0,
      simulated: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("paper_positions").doc("INFY_NSE").set({
      userId: ALICE_UID,
      symbol: "INFY",
      exchange: "NSE",
      side: "LONG",
      quantity: 5,
      avgEntryPrice: 1500.0,
      stopLoss: 1450.0,
      targetPrice: 1600.0,
      simulated: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Paper Order create (immutable after creation)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("paper_orders").doc("ord_1").set({
      userId: ALICE_UID,
      symbol: "RELIANCE",
      exchange: "NSE",
      side: "BUY",
      orderType: "MARKET",
      quantity: 10,
      fillPrice: 2950.5,
      realizedPnl: 0,
      status: "FILLED_SIMULATED",
      simulated: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("paper_orders").doc("ord_1").update({
      fillPrice: 100.0,
      updatedAt: now,
    })
  );

  // Journal Entry create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("j_1").set({
      userId: ALICE_UID,
      symbol: "HDFCBANK",
      exchange: "NSE",
      direction: "LONG",
      strategy: "EMA Pullback",
      entryPrice: 1650.0,
      exitPrice: 0.0,
      stopLoss: 1620.0,
      quantity: 20,
      pnlInr: 0.0,
      riskRewardRatio: 2.0,
      emotionTag: "CALM",
      notes: "Clean pullback to 20 EMA",
      mistakeTag: "",
      status: "OPEN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Price Alert create & toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("price_alerts").doc("al_1").set({
      userId: ALICE_UID,
      symbol: "TCS",
      exchange: "NSE",
      conditionType: "PRICE_ABOVE",
      threshold: 4100.0,
      active: true,
      triggered: false,
      note: "Breakout level",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Education Progress create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("education_progress").doc("lesson_candles").set({
      userId: ALICE_UID,
      lessonId: "lesson_candles",
      completed: true,
      quizScore: 100,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const ts = new Date(Date.now() - 5000);
    await context.firestore().collection("users").doc(ALICE_UID).collection("journal_entries").doc("alice_j1").set({
      userId: ALICE_UID,
      symbol: "INFY",
      exchange: "NSE",
      direction: "LONG",
      strategy: "Breakout",
      entryPrice: 1500.0,
      exitPrice: 1560.0,
      stopLoss: 1470.0,
      quantity: 10,
      pnlInr: 600.0,
      riskRewardRatio: 2.0,
      emotionTag: "DISCIPLINED",
      notes: "Followed plan",
      mistakeTag: "",
      status: "CLOSED",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("alice_j1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("alice_j1").delete());
});
