const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "teacher_alice_01";
const BOB_UID = "teacher_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    teacherName: "Ibu Siti Rahma",
    teacherEmail: "siti@bentenna.sch.id",
    schoolName: "UPT SD Negeri 029 Bentenna",
    principalName: "",
    principalNip: "",
    teacherNip: "",
    schoolCity: "Baebunta",
    semester: "GANJIL",
    academicYear: "2026/2027",
    homeroomClass: "Kelas 4",
    arrivalCutoff: "07:30",
    departureStart: "12:00",
    autoOpenWhatsApp: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStudent(uid, ts) {
  return {
    userId: uid,
    fullName: "Ahmad Fauzan",
    nisn: "0123456789",
    nis: "1024",
    gender: "L",
    className: "Kelas 4",
    parentName: "Bapak Rahman",
    parentPhone: "6281234567890",
    qrCodeValue: "BENTENNA-0123456789",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAttendance(uid, studentId, ts) {
  return {
    userId: uid,
    studentId,
    studentName: "Ahmad Fauzan",
    nisn: "0123456789",
    className: "Kelas 4",
    parentName: "Bapak Rahman",
    parentPhone: "6281234567890",
    dateKey: "2026-12-19",
    monthKey: "2026-12",
    status: "HADIR",
    checkInTime: "07:15:20",
    checkOutTime: "",
    waCheckInSent: false,
    waCheckOutSent: false,
    notes: "",
    recordedMethod: "QR",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("attendance").get()
  );
});

test("Teacher profile create and partial update succeed; immutable fields protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      arrivalCutoff: "07:15",
      autoOpenWhatsApp: false,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject delete profile
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Student CRUD and shadow/invalid payload guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("students");

  await assertSucceeds(col.doc("stu_01").set(validStudent(ALICE_UID, created)));
  await assertSucceeds(col.get());

  await assertSucceeds(
    col.doc("stu_01").update({
      className: "Kelas 5",
      updatedAt: updated,
    })
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    col.doc("stu_02").set({
      ...validStudent(ALICE_UID, created),
      id: "stu_02",
    })
  );

  // Reject invalid phone characters
  await assertFails(
    col.doc("stu_03").set({
      ...validStudent(ALICE_UID, created),
      parentPhone: "+62-812-abc",
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("stu_04").set({
      ...validStudent(ALICE_UID, new Date(Date.now() + 60000)),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    col.doc("stu_01").update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(col.doc("stu_01").delete());
});

test("Attendance QR check-in, check-out, WA mark, and date/month queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const attCol = aliceDb.collection("users").doc(ALICE_UID).collection("attendance");

  await assertSucceeds(
    attCol.doc("2026-12-19_stu_01").set(validAttendance(ALICE_UID, "stu_01", created))
  );

  // Check-out partial update
  await assertSucceeds(
    attCol.doc("2026-12-19_stu_01").update({
      checkOutTime: "12:15:05",
      waCheckOutSent: true,
      updatedAt: updated,
    })
  );

  // Queries mirroring AttendanceRepository
  await assertSucceeds(attCol.where("dateKey", "==", "2026-12-19").get());
  await assertSucceeds(attCol.where("monthKey", "==", "2026-12").get());

  // Reject mismatched monthKey vs dateKey
  await assertFails(
    attCol.doc("2026-12-20_stu_01").set({
      ...validAttendance(ALICE_UID, "stu_01", created),
      dateKey: "2026-12-20",
      monthKey: "2026-11",
    })
  );

  // Reject invalid status enum
  await assertFails(
    attCol.doc("2026-12-19_stu_01").update({
      status: "BOLOS",
      updatedAt: updated,
    })
  );

  // Reject mutating immutable studentId
  await assertFails(
    attCol.doc("2026-12-19_stu_01").update({
      studentId: "stu_99",
      updatedAt: updated,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_01")
      .set(validStudent(ALICE_UID, ts));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("attendance")
      .doc("2026-12-19_stu_01")
      .set(validAttendance(ALICE_UID, "stu_01", ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("attendance")
      .doc("2026-12-19_stu_01")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_01")
      .delete()
  );
});
