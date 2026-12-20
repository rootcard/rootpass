// The source of the first half R ([S1-1], [S1-2]): a rootcard identity or a master password (SPEC §3.1). Every page
// decides it from the account id through the core and applies only that source's rules.
import { unb64 } from './device.js';

/** Whether `account` is a password identity ([S1-2]). */
export const isPassword = (core, account) => core.accountSource(account) === 'password';

/** What the secret behind R is called, for labels and messages. */
export const secretName = (password) => (password ? 'master password' : 'rootcard password');

/**
 * R of an unlocked password identity from the typed master password ([PW-2]), checked against the open store's
 * `pin(R)` ([HED-6], [PW-4]): the pin lives only in the encrypted body. The caller erases the result.
 */
export function typedR(core, password, account, store) {
  const r = core.seedFromPassword(password, account);
  try {
    core.seedCheckPin(r, unb64(JSON.parse(store.body()).seed));
  } catch {
    r.fill(0);
    throw new Error('wrong_password');
  }
  return r;
}

/** Messages for the codes a password identity adds. */
export const S1_ERRORS = {
  wrong_password: 'That is not the master password.',
  weak_password: 'The master password needs at least 12 characters.',
  not_allowed: 'This sync server does not accept identities with a master password.',
  seed_changed: 'The master password typed on the new device is not this rootpass\'s. Start again on the new device.',
};
