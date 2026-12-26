// TODO: paste real firebaseConfig from Firebase console (Project settings → Web app)
// in place of these placeholders. App must run and show the Login screen regardless.
import { initializeApp } from 'firebase/app';
import {
  initializeFirestore,
  getFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from 'firebase/firestore';
import { getAuth } from 'firebase/auth';
import { getStorage } from 'firebase/storage';

export const firebaseConfig = {
  apiKey: 'PASTE_ME',
  authDomain: 'PASTE_ME',
  projectId: 'PASTE_ME',
  storageBucket: 'PASTE_ME',
  messagingSenderId: 'PASTE_ME',
  appId: 'PASTE_ME',
};

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const storage = getStorage(app);

let firestore;
try {
  // Web equivalent of enableIndexedDbPersistence().
  firestore = initializeFirestore(app, {
    localCache: persistentLocalCache({
      tabManager: persistentMultipleTabManager(),
    }),
  });
} catch (e) {
  // Already initialized (e.g. HMR) or persistence unavailable in this browser.
  firestore = getFirestore(app);
}

export { firestore as db };
