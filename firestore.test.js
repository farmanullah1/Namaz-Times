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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatedAt() {
  return new Date(Date.now() - 5000);
}

function validUpdatedAt() {
  return new Date(Date.now() - 1000);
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

test("Unauthenticated users cannot read or write any user-scoped collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profile").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("prayerLogs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        prayer: "FAJR",
        trackingDate: "2026-11-28",
        completedAtMillis: 1795850000000,
        context: "MOSQUE",
        tags: "",
        note: "",
        deviceUpdatedAtMillis: 1795850000000,
        createdAt: validCreatedAt(),
        updatedAt: validUpdatedAt(),
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("zakatSnapshots").get()
  );
});

test("Cross-user isolation blocks Bob from reading, writing, updating, or deleting Alice's data", async () => {
  const created = validCreatedAt();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("zakatSnapshots")
      .doc("snap_2026")
      .set({
        userId: ALICE_UID,
        label: "Ramadan 1447",
        hijriYear: "1447",
        gregorianDate: "2026-03-20",
        nisabStandard: "GOLD",
        nisabThresholdAmount: 6500.0,
        totalAssets: 20000.0,
        totalLiabilities: 2000.0,
        netZakatableWealth: 18000.0,
        zakatDue: 450.0,
        aboveNisab: true,
        note: "Annual check",
        savedAtMillis: 1773964800000,
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("zakatSnapshots").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("zakatSnapshots")
      .doc("snap_2026")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("zakatSnapshots")
      .doc("snap_2026")
      .update({ note: "Tampered", updatedAt: validUpdatedAt() })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("zakatSnapshots")
      .doc("snap_2026")
      .delete()
  );
});

test("Owner can create, update, list, and delete profile settings while rejecting ghost fields and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("profile")
    .doc("settings");
  const created = validCreatedAt();

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      themeMode: "system",
      use24HourClock: false,
      calculationPreset: "ISNA",
      asrMethod: "SHAFI",
      highLatitudeRule: "MIDDLE_OF_THE_NIGHT",
      hijriSource: "UMM_AL_QURA",
      hijriAdjustmentDays: 0,
      snoozeMinutes: 10,
      qasrThresholdKm: 77.7,
      manualTravelMode: false,
      zakatNisabStandard: "GOLD",
      remindersEnabled: true,
      deviceUpdatedAtMillis: 1795850000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    profileRef.update({
      snoozeMinutes: 15,
      manualTravelMode: true,
      homePlaceId: "home_place_1",
      deviceUpdatedAtMillis: 1795850005000,
      updatedAt: validUpdatedAt(),
    })
  );

  // List works on empty or populated subcollection for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").get()
  );

  // Reject wrong docId for profile
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("other_doc")
      .set({
        userId: ALICE_UID,
        themeMode: "system",
        use24HourClock: false,
        calculationPreset: "ISNA",
        asrMethod: "SHAFI",
        highLatitudeRule: "MIDDLE_OF_THE_NIGHT",
        hijriSource: "UMM_AL_QURA",
        hijriAdjustmentDays: 0,
        snoozeMinutes: 10,
        qasrThresholdKm: 77.7,
        manualTravelMode: false,
        zakatNisabStandard: "GOLD",
        remindersEnabled: true,
        deviceUpdatedAtMillis: 1795850000000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject ghost field / shadow update
  await assertFails(
    profileRef.update({
      snoozeMinutes: 10,
      isAdmin: true,
      updatedAt: validUpdatedAt(),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: validUpdatedAt(),
      updatedAt: validUpdatedAt(),
    })
  );

  // Reject tampered future timestamp (> request.time)
  await assertFails(
    profileRef.update({
      snoozeMinutes: 10,
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Owner can sync places, mosques, schedules, overrides, reminderPrefs, prayerLogs, qada, quran, duas, and zakatSnapshots", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const created = validCreatedAt();

  await assertSucceeds(
    userDoc.collection("places").doc("place_home").set({
      userId: ALICE_UID,
      displayName: "Toronto, CA",
      latitude: 43.6532,
      longitude: -79.3832,
      geofenceRadiusMeters: 250,
      timezoneId: "America/Toronto",
      priorityRank: 1,
      enabled: true,
      priorityLocation: true,
      deviceUpdatedAtMillis: 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("mosques").doc("mosque_1").set({
      userId: ALICE_UID,
      name: "Masjid Al-Noor",
      addressLabel: "123 Main St",
      latitude: 43.65,
      longitude: -79.38,
      timezoneId: "America/Toronto",
      enabled: true,
      archived: false,
      userPriority: 1,
      notes: "Jumuah 1:15 PM",
      scheduleRevision: 2,
      deviceUpdatedAtMillis: 2000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("mosqueSchedules").doc("sched_1").set({
      userId: ALICE_UID,
      mosqueId: "mosque_1",
      kind: "FIXED",
      label: "Daily Fixed",
      revision: 2,
      active: true,
      entries: [
        { prayer: "FAJR", adhan: "05:30", iqamah: "06:00" },
        { prayer: "DHUHR", adhan: "12:15", iqamah: "13:00" },
      ],
      deviceUpdatedAtMillis: 2000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("mosqueOverrides").doc("mosque_1_2026-11-28_FAJR").set({
      userId: ALICE_UID,
      mosqueId: "mosque_1",
      date: "2026-11-28",
      prayer: "FAJR",
      adhan: "05:35",
      iqamah: "06:05",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("reminderPrefs").doc("mosque_1_FAJR").set({
      userId: ALICE_UID,
      mosqueId: "mosque_1",
      prayer: "FAJR",
      adhanEnabled: true,
      iqamahEnabled: true,
      preAdhanMinutes: 10,
      preIqamahMinutes: 5,
      soundMode: "SYSTEM",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("prayerLogs").doc("log_1").set({
      userId: ALICE_UID,
      prayer: "FAJR",
      trackingDate: "2026-11-28",
      scheduledAdhanMillis: 1795850000000,
      scheduledIqamahMillis: 1795851800000,
      completedAtMillis: 1795851900000,
      mosqueId: "mosque_1",
      placeId: "place_home",
      scheduleRevision: 2,
      context: "MOSQUE",
      tags: "congregation",
      note: "",
      deviceUpdatedAtMillis: 1795851900000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("qadaRecords").doc("qada_1").set({
      userId: ALICE_UID,
      prayer: "ASR",
      performedDate: "2026-11-28",
      note: "Made up after Asr",
      clientCreatedAtMillis: 1795860000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("quranSessions").doc("sess_1").set({
      userId: ALICE_UID,
      dateKey: "2026-11-28",
      occurredAtMillis: 1795860000000,
      rukus: 3,
      surah: "Al-Baqarah",
      rukuNumber: 5,
      note: "Morning portion",
      correction: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("quranBookmarks").doc("2_5").set({
      userId: ALICE_UID,
      rukuKey: "2:5",
      bookmarked: true,
      note: "Reflect on Ayat Al-Birr",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("duaJournal").doc("dua_1").set({
      userId: ALICE_UID,
      title: "Traveler's Dua",
      arabic: "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا",
      notes: "Read before departure",
      tag: "Travel",
      favorite: true,
      deviceUpdatedAtMillis: 3000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("zakatSnapshots").doc("zakat_2026").set({
      userId: ALICE_UID,
      label: "1447 AH Annual Audit",
      hijriYear: "1447",
      gregorianDate: "2026-11-28",
      nisabStandard: "GOLD",
      nisabThresholdAmount: 7200.0,
      totalAssets: 25000.0,
      totalLiabilities: 3000.0,
      netZakatableWealth: 22000.0,
      zakatDue: 550.0,
      aboveNisab: true,
      note: "Paid locally",
      savedAtMillis: 1795865000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative validation cases: invalid ID, @DocumentId leak, spoofing userId, out-of-range latitude
  await assertFails(
    userDoc.collection("places").doc("bad id!").set({
      userId: ALICE_UID,
      displayName: "Bad",
      geofenceRadiusMeters: 250,
      timezoneId: "UTC",
      priorityRank: 1,
      enabled: true,
      priorityLocation: false,
      deviceUpdatedAtMillis: 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    userDoc.collection("places").doc("place_bad_id_prop").set({
      id: "place_bad_id_prop",
      userId: ALICE_UID,
      displayName: "Has extra id",
      geofenceRadiusMeters: 250,
      timezoneId: "UTC",
      priorityRank: 1,
      enabled: true,
      priorityLocation: false,
      deviceUpdatedAtMillis: 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    userDoc.collection("places").doc("place_spoof").set({
      userId: BOB_UID,
      displayName: "Spoof",
      geofenceRadiusMeters: 250,
      timezoneId: "UTC",
      priorityRank: 1,
      enabled: true,
      priorityLocation: false,
      deviceUpdatedAtMillis: 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can manage deletion tombstones while invalid entity types, cross-user access, and immutable key tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceTomb = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tombstones")
    .doc("MOSQUE_mosque_1");
  const created = validCreatedAt();

  await assertSucceeds(
    aliceTomb.set({
      userId: ALICE_UID,
      entityType: "MOSQUE",
      docId: "mosque_1",
      deletedAtMillis: 1795865000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceTomb.update({
      deletedAtMillis: 1795865005000,
      updatedAt: validUpdatedAt(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tombstones").get()
  );

  // Immutable entityType/docId cannot be changed on update
  await assertFails(
    aliceTomb.update({
      entityType: "PLACE",
      updatedAt: validUpdatedAt(),
    })
  );

  // Unknown entityType rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tombstones")
      .doc("UNKNOWN_1")
      .set({
        userId: ALICE_UID,
        entityType: "UNKNOWN_COLLECTION",
        docId: "1",
        deletedAtMillis: 1795865000000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user Bob denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tombstones")
      .doc("MOSQUE_mosque_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tombstones")
      .doc("MOSQUE_mosque_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(aliceTomb.delete());
});
