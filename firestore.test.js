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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProfile(uid, now) {
  return {
    userId: uid,
    displayName: "Alice",
    hobbies: ["Sketching", "Trail Running"],
    values: ["Discipline", "Vitality"],
    interests: ["Design", "Neuroscience"],
    mainGoal: "Launch my independent design studio and run a 10K",
    targetDays: 90,
    age: 26,
    gender: "female",
    heightCm: 168,
    weightKg: 66.5,
    targetWeightKg: 60.0,
    commitmentIntensity: "ambitious",
    onboardingDone: true,
    visionHeadline: "Architect of Daily Momentum",
    sixtyDayProjection: "By Day 90 you will have completed 90 focused sprints.",
    projectedOutcomes: ["Complete portfolio", "Run 10K"],
    currentDay: 1,
    auraXp: 100,
    auraLevel: 1,
    currentStreak: 1,
    longestStreak: 1,
    lastActiveDate: "2026-12-02",
    goalProgress: 5,
    healthProgress: 10,
    mindsetProgress: 10,
    motivationProgress: 15,
    latestBadgeTitle: "Spark of Purpose",
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write user profiles, leaderboards, or posts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("leaderboard_entries").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("accountability_posts").where("visibility", "==", "public").get());
});

test("User profile: owner create & partial update succeed; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now))
  );

  // Partial update of progress & Aura XP
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      auraXp: 250,
      auraLevel: 2,
      currentStreak: 2,
      longestStreak: 2,
      goalProgress: 18,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update of body profile & target weight
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      age: 27,
      gender: "female",
      heightCm: 168,
      weightKg: 65.0,
      startingWeightKg: 66.5,
      targetWeightKg: 59.5,
      commitmentIntensity: "monk_mode",
      updatedAt: new Date(Date.now() - 800),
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

  // Reject Bob reading or writing Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ auraXp: 9999, updatedAt: now }));
});

test("User subcollections: roadmap_phases, habits, daily_quests, badges obey owner isolation & rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Roadmap Phase
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("roadmap_phases").doc("phase_1").set({
      userId: ALICE_UID,
      phaseNumber: 1,
      dayRangeLabel: "Days 1-15",
      title: "Foundation Forge",
      focusArea: "Build unshakeable morning cadence",
      expectedAchievement: "15 consecutive days of focused execution",
      keyMilestones: ["Define core scope", "Hit 7-day streak"],
      dailyFocusTemplate: "25m deep sprint + hydration",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Habit Item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      userId: ALICE_UID,
      title: "Deep Focus Block",
      pillar: "main_goal",
      microAction: "Spend 30 uninterrupted minutes on main goal",
      auraReward: 35,
      completedDate: "",
      totalCompletions: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      completedDate: "2026-12-02",
      totalCompletions: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Daily Quest (active -> completed transition allowed, second update blocked)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_quests").doc("day_2026_12_02").set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      dayNumber: 1,
      eventTitle: "The Dawn Accord",
      eventNarrative: "Your studio compass sparks to life on Day 1.",
      challengeTitle: "Sketch 3 Core Concepts",
      challengePrompt: "Draft three bold directions before noon.",
      healthTip: "Drink 500ml water before coffee.",
      mindsetAnchor: "Progress over perfection.",
      auraReward: 120,
      questStatus: "active",
      reflectionNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_quests").doc("day_2026_12_02").update({
      questStatus: "completed",
      reflectionNote: "Completed all three sketches!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot update completed quest again
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_quests").doc("day_2026_12_02").update({
      questStatus: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Custom Badge (immutable after create)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("badge_1").set({
      userId: ALICE_UID,
      title: "Auric Pioneer",
      lore: "Forged on the first dawn of your 60-day ascent.",
      rarity: "solar",
      emblemType: "compass",
      triggerReason: "Completed Day 1 Challenge",
      auraBonus: 75,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("badge_1").update({
      auraBonus: 299,
    })
  );

  // Bob cannot list Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_quests").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("badges").get());
});

test("Leaderboard, cheers & accountability posts: filtered public reads succeed, unfiltered or spoofing fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set({
      userId: ALICE_UID,
      visibility: "public",
      displayName: "Alice",
      mainGoal: "Launch my independent design studio",
      auraLevel: 2,
      auraXp: 250,
      currentStreak: 3,
      currentDay: 3,
      latestBadgeTitle: "Auric Pioneer",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can query public leaderboard entries with visibility filter
  await assertSucceeds(
    bobDb.collection("leaderboard_entries").where("visibility", "==", "public").get()
  );

  // Unfiltered leaderboard query fails
  await assertFails(bobDb.collection("leaderboard_entries").get());

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      auraXp: 0,
      updatedAt: now,
    })
  );

  // Bob can send a cheer to Alice
  await assertSucceeds(
    bobDb.collection("leaderboard_entries").doc(ALICE_UID).collection("cheers").doc(BOB_UID).set({
      fromUid: BOB_UID,
      fromName: "Bob",
      message: "Keep that Day 3 streak blazing!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can list cheers sent to Alice
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).collection("cheers").get()
  );

  // Bob cannot list cheers sent to Alice
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(ALICE_UID).collection("cheers").get()
  );

  // Accountability post
  await assertSucceeds(
    aliceDb.collection("accountability_posts").doc("post_1").set({
      userId: ALICE_UID,
      visibility: "public",
      authorName: "Alice",
      authorAuraLevel: 2,
      mainGoal: "Launch my independent design studio",
      message: "Locked in Day 3 sprint — energy is high!",
      streakDays: 3,
      dayNumber: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("accountability_posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("accountability_posts").get());
});

test("Full saveOnboardingBundle batch flow: non-existent gets, initial create batch, and re-onboarding update batch succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Pre-checks mirror saveOnboardingBundle() before documents exist
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("roadmap_phases").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("badge_genesis").get());
  await assertSucceeds(aliceDb.collection("leaderboard_entries").doc(ALICE_UID).get());

  // Non-owner cannot get a non-existent leaderboard entry
  await assertFails(bobDb.collection("leaderboard_entries").doc(ALICE_UID).get());

  // Full atomic onboarding batch create (users + 9 10-day phases for 90d + 4 habits + genesis badge + leaderboard_entries)
  const batch1 = aliceDb.batch();
  batch1.set(aliceDb.collection("users").doc(ALICE_UID), validUserProfile(ALICE_UID, now));
  for (let i = 1; i <= 9; i++) {
    batch1.set(aliceDb.collection("users").doc(ALICE_UID).collection("roadmap_phases").doc(`phase_${i}`), {
      userId: ALICE_UID,
      phaseNumber: i,
      dayRangeLabel: `Days ${(i - 1) * 10 + 1}-${i * 10}`,
      title: `Checkpoint ${i}`,
      focusArea: "Launch my independent design studio",
      expectedAchievement: `Milestone ${i} outcome`,
      keyMilestones: ["Step A", "Step B", "Step C"],
      dailyFocusTemplate: "30m deep work",
      createdAt: now,
      updatedAt: now,
    });
  }
  const pillars = ["main_goal", "health", "mindset", "motivation"];
  for (let i = 1; i <= 4; i++) {
    batch1.set(aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc(`habit_${i}`), {
      userId: ALICE_UID,
      title: `Habit ${i}`,
      pillar: pillars[i - 1],
      microAction: "Take 15 focused minutes today",
      auraReward: 30,
      completedDate: "",
      totalCompletions: 0,
      createdAt: now,
      updatedAt: now,
    });
  }
  batch1.set(aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("badge_genesis"), {
    userId: ALICE_UID,
    title: "Day 1 Starter",
    lore: "Earned for taking the first step on your plan.",
    rarity: "solar",
    emblemType: "compass",
    triggerReason: "Day 1 Start",
    auraBonus: 60,
    createdAt: now,
  });
  batch1.set(aliceDb.collection("leaderboard_entries").doc(ALICE_UID), {
    userId: ALICE_UID,
    visibility: "public",
    displayName: "Alice",
    mainGoal: "Launch my independent design studio and run a 10K",
    auraLevel: 1,
    auraXp: 100,
    currentStreak: 1,
    currentDay: 1,
    targetDays: 90,
    latestBadgeTitle: "Day 1 Starter",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch1.commit());

  // Re-onboarding / retry batch update when documents already exist
  const later = new Date(Date.now() - 1000);
  const batch2 = aliceDb.batch();
  batch2.update(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "Alice Updated",
    targetDays: 90,
    visionHeadline: "Fresh Focus",
    updatedAt: later,
  });
  for (let i = 1; i <= 9; i++) {
    batch2.update(aliceDb.collection("users").doc(ALICE_UID).collection("roadmap_phases").doc(`phase_${i}`), {
      dayRangeLabel: `Days ${(i - 1) * 10 + 1}-${i * 10}`,
      title: `Updated Checkpoint ${i}`,
      focusArea: "Updated focus",
      expectedAchievement: "Updated achievement",
      keyMilestones: ["New A", "New B"],
      dailyFocusTemplate: "Updated rhythm",
      updatedAt: later,
    });
  }
  for (let i = 1; i <= 4; i++) {
    batch2.update(aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc(`habit_${i}`), {
      title: `Updated Habit ${i}`,
      microAction: "Updated daily step",
      completedDate: "",
      totalCompletions: 0,
      updatedAt: later,
    });
  }
  batch2.update(aliceDb.collection("leaderboard_entries").doc(ALICE_UID), {
    displayName: "Alice Updated",
    targetDays: 90,
    updatedAt: later,
  });
  await assertSucceeds(batch2.commit());
});

test("Food logs subcollection: owner create, list, delete succeed; invalid bounds & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validLog = {
    userId: ALICE_UID,
    dateKey: "2026-12-03",
    mealType: "breakfast",
    foodDescription: "2 scrambled eggs, avocado toast, black coffee",
    mealName: "Eggs & Avocado Toast",
    calories: 430,
    proteinGrams: 21,
    carbsGrams: 28,
    fatGrams: 25,
    fiberGrams: 7,
    nutritionTag: "Balanced Start",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_1").set(validLog)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").get()
  );

  // Reject out-of-range calories & invalid mealType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_bad_cal").set({
      ...validLog,
      calories: 50000,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_bad_type").set({
      ...validLog,
      mealType: "midnight_feast",
    })
  );

  // Reject cross-user read, create, and delete
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("food_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_hijack").set({
      ...validLog,
      userId: BOB_UID,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_1").delete()
  );

  // Owner can delete their own food log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("food_1").delete()
  );
});


