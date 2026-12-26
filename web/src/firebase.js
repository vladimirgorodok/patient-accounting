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
  apiKey: 'AIzaSyBqRlPh1B8oDGNUuw6jWA041KQlOjkJ6Wc',
  authDomain: 'patients-8c4e4.firebaseapp.com',
  projectId: 'patients-8c4e4',
  storageBucket: 'patients-8c4e4.firebasestorage.app',
  messagingSenderId: '882049876174',
  appId: '1:882049876174:web:555ebd0a982832ec78d09f',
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
