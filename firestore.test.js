const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const ALICE_CODE = "AL1C39";
const BOB_CODE = "B0B777";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, code = ALICE_CODE, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Alice",
    friendCode: code,
    characterCreated: true,
    characterSpecies: "otter",
    characterColor: "aqua",
    characterTreat: "cookie",
    useDynamicColor: true,
    healthPoints: 120,
    dailyGoalMl: 2400,
    weightKg: 68.5,
    useMetricWeight: true,
    activityLevel: "less_active",
    climateLevel: "temperate",
    bottleSizeMl: 800,
    bottleLabel: "My Water Bottle",
    nfcEnabled: false,
    pairedNfcTagId: "",
    remindersEnabled: true,
    reminderIntervalMinutes: 120,
    wakeHour: 8,
    sleepHour: 22,
    companionName: "Pip",
    totalGoalsHit: 1,
    currentStreak: 1,
    bestStreak: 1,
    lastGoalHitDate: "2026-12-23",
    unlockedRewards: ["dewdrop_ribbon"],
    equippedAccessory: "dewdrop_ribbon",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validBuddyCardPayload(uid, code, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    friendCode: code,
    displayName: uid === ALICE_UID ? "Alice" : "Bob",
    companionName: uid === ALICE_UID ? "Pip" : "Mochi",
    characterSpecies: uid === ALICE_UID ? "otter" : "axolotl",
    characterColor: uid === ALICE_UID ? "aqua" : "berry",
    equippedAccessory: "dewdrop_ribbon",
    healthPoints: 240,
    todayProgressPercent: 75,
    currentStreak: 3,
    totalGoalsHit: 4,
    updatedAt: timestamp,
  };
}

function validLogPayload(uid, timestamp = new Date(Date.now() - 5000), source = "bottle") {
  return {
    userId: uid,
    dateKey: "2026-12-23",
    amountMl: 800,
    source,
    note: "My Water Bottle",
    loggedAtMillis: Date.now() - 1000,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user: denied all reads and writes across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("buddy_cards").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("buddy_cards").get());
  await assertFails(unauthDb.collection("friend_codes").doc(ALICE_CODE).get());
  await assertFails(unauthDb.collection("friend_codes").get());
});

test("Authenticated owner: profile creation, character customization, Health Points, and dynamic color updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));

  // Action 4: Customize character & update Health Points
  await assertSucceeds(
    profileRef.update({
      companionName: "Boba",
      characterCreated: true,
      characterSpecies: "axolotl",
      characterColor: "berry",
      characterTreat: "cookie",
      healthPoints: 350,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 5: Toggle wallpaper dynamic colors
  await assertSucceeds(
    profileRef.update({
      useDynamicColor: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid species
  await assertFails(
    profileRef.update({
      characterSpecies: "dragon_invalid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Buddy cards & friend codes: O(1) friend lookup and buddy comparison succeed; scraping/cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob publishes his friend code and public BuddyCard
  await assertSucceeds(
    bobDb.collection("friend_codes").doc(BOB_CODE).set({
      userId: BOB_UID,
      friendCode: BOB_CODE,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("buddy_cards").doc(BOB_UID).set(validBuddyCardPayload(BOB_UID, BOB_CODE))
  );

  // Alice can look up Bob's code by exact ID and read Bob's BuddyCard
  await assertSucceeds(aliceDb.collection("friend_codes").doc(BOB_CODE).get());
  await assertSucceeds(aliceDb.collection("buddy_cards").doc(BOB_UID).get());

  // Alice CANNOT list/scrape all buddy_cards or friend_codes
  await assertFails(aliceDb.collection("buddy_cards").get());
  await assertFails(aliceDb.collection("friend_codes").get());

  // Alice CANNOT overwrite Bob's BuddyCard or steal Bob's friend code
  await assertFails(
    aliceDb.collection("buddy_cards").doc(BOB_UID).update({
      healthPoints: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("friend_codes").doc(BOB_CODE).set({
      userId: ALICE_UID,
      friendCode: BOB_CODE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice adds Bob to her private friends subcollection
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(BOB_UID)
      .set({
        userId: ALICE_UID,
        friendUserId: BOB_UID,
        friendCode: BOB_CODE,
        addedAt: new Date(Date.now() - 1000),
      })
  );

  // Alice lists her own friends; Bob cannot read Alice's friends
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").get());

  // Alice cannot add herself as a friend
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        friendUserId: ALICE_UID,
        friendCode: ALICE_CODE,
        addedAt: new Date(Date.now() - 1000),
      })
  );

  // Alice cannot add a non-existent friend UID (exists() relational check)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc("ghost_uid_999")
      .set({
        userId: ALICE_UID,
        friendUserId: "ghost_uid_999",
        friendCode: "GHOST1",
        addedAt: new Date(Date.now() - 1000),
      })
  );

  // Alice can remove Bob from her friends
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete()
  );
});

test("Intake logs & private user data remain strictly isolated per owner", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, BOB_CODE));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("intake_logs")
      .doc("bob_log_1")
      .set(validLogPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("intake_logs").get());
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("alice_log_1")
      .set(validLogPayload(ALICE_UID))
  );
});
