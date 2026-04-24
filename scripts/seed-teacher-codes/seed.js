/**
 * חד-פעמי: יוצר את הקולקציה teacher_registration_codes עם 5 מסמכים.
 *
 * אימות (בחר אחת):
 * 1) קובץ מפתח שירות:
 *    node seed.js /path/to/serviceAccountKey.json
 *    או שמור כ-serviceAccountKey.json בתיקייה זו
 * 2) Application Default Credentials (למשל GOOGLE_APPLICATION_CREDENTIALS או gcloud adc)
 */

const fs = require('fs');
const path = require('path');
const admin = require('firebase-admin');

const COLLECTION = 'teacher_registration_codes';

function normalizeDocumentId(raw) {
  if (!raw || typeof raw !== 'string') return '';
  return raw.trim().replace(/\//g, '-').toUpperCase();
}

const RAW_CODES = [
  'EH-REG-2025-01',
  'EH-REG-2025-02',
  'EH-REG-2025-03',
  'EH-REG-2025-04',
  'EH-REG-2025-05',
];

function readProjectIdFromGoogleServices() {
  try {
    const p = path.join(__dirname, '..', '..', 'app', 'google-services.json');
    const j = JSON.parse(fs.readFileSync(p, 'utf8'));
    return j.project_info && j.project_info.project_id;
  } catch {
    return null;
  }
}

function initFirebaseAdmin() {
  if (admin.apps.length) return;

  const keyPathArg = process.argv[2] ? path.resolve(process.argv[2]) : null;
  const keyPathEnv = process.env.GOOGLE_APPLICATION_CREDENTIALS
    ? path.resolve(process.env.GOOGLE_APPLICATION_CREDENTIALS)
    : null;
  const keyPathDefault = path.join(__dirname, 'serviceAccountKey.json');

  const candidates = [keyPathArg, keyPathEnv, keyPathDefault].filter(Boolean);
  const keyFile = candidates.find((p) => fs.existsSync(p));

  if (keyFile) {
    // eslint-disable-next-line import/no-dynamic-require, global-require
    const serviceAccount = require(keyFile);
    admin.initializeApp({
      credential: admin.credential.cert(serviceAccount),
    });
    console.log('מאתחל עם מפתח שירות:', keyFile);
    return;
  }

  const projectId =
    process.env.FIREBASE_PROJECT_ID ||
    readProjectIdFromGoogleServices() ||
    'eashebrew';

  if (keyPathArg && !fs.existsSync(keyPathArg)) {
    throw new Error(`לא נמצא קובץ מפתח: ${keyPathArg}`);
  }

  console.log('מאתחל עם Application Default Credentials, projectId:', projectId);
  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
    projectId,
  });
}

async function main() {
  initFirebaseAdmin();

  const db = admin.firestore();
  const batch = db.batch();

  for (const raw of RAW_CODES) {
    const docId = normalizeDocumentId(raw);
    if (!docId) {
      throw new Error(`קוד ריק אחרי נרמול: ${raw}`);
    }
    const ref = db.collection(COLLECTION).doc(docId);
    batch.set(
      ref,
      {
        active: true,
        seededAt: admin.firestore.FieldValue.serverTimestamp(),
        note: 'נוצר ע״י scripts/seed-teacher-codes/seed.js',
      },
      { merge: true }
    );
    console.log('→ מסמך:', docId);
  }

  await batch.commit();
  console.log('\nבוצע. הקודים שהמורה מקליד (ללא רגישות לאותיות):');
  for (const raw of RAW_CODES) {
    console.log('  •', normalizeDocumentId(raw));
  }
}

main().catch((err) => {
  console.error(err);
  const msg = String(err && err.message ? err.message : err);
  if (msg.includes('default credentials') || msg.includes('Could not load')) {
    console.error(
      '\nחסר אימות ל-Firebase Admin. הורידו מפתח שירות (JSON) מ-Firebase Console →' +
        ' Project settings → Service accounts → Generate new private key, ואז:\n' +
        '  node seed.js /נתיב/לקובץ.json\n'
    );
  }
  process.exit(1);
});
