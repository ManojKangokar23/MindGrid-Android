package com.brainarena.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;

import androidx.test.core.app.ApplicationProvider;

import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.PasswordHasher;
import com.brainarena.app.utils.SessionManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {36})
public class PasswordHasherAndAuthTest {
    private Context context;
    private UserRepository userRepository;
    private SessionManager sessionManager;
    private BrainArenaDatabase db;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("brainarena_session_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        db = BrainArenaDatabase.initInMemoryForTesting(context);
        userRepository = new UserRepository(context);
        sessionManager = new SessionManager(context);
    }

    @After
    public void tearDown() {
        BrainArenaDatabase.resetInstanceForTesting();
    }

    @Test
    public void passwordHasher_usesUniqueSaltAndVerifiesCorrectly() {
        String h1 = PasswordHasher.hashPassword("BrainPower99!");
        String h2 = PasswordHasher.hashPassword("BrainPower99!");
        assertNotEquals("Hashes for identical passwords must have distinct random salts", h1, h2);
        assertTrue(PasswordHasher.verifyPassword("BrainPower99!", h1));
        assertTrue(PasswordHasher.verifyPassword("BrainPower99!", h2));
        assertFalse(PasswordHasher.verifyPassword("WrongPass!", h1));
        assertFalse(PasswordHasher.verifyPassword("BrainPower99!", "malformed"));
        assertFalse(PasswordHasher.verifyPassword(null, h1));
    }

    @Test
    public void register_duplicateRejected_andLoginSucceedsAndFailsProperly() throws Exception {
        AtomicReference<UserEntity> registeredRef = new AtomicReference<>();
        CountDownLatch regLatch = new CountDownLatch(1);
        userRepository.register("alex_mca", "Alex Tester", "secret123", 2, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                registeredRef.set(user);
                regLatch.countDown();
            }

            @Override
            public void onError(String message) {
                regLatch.countDown();
            }
        });
        awaitWithMainLooper(regLatch);

        UserEntity created = registeredRef.get();
        assertNotNull(created);
        assertTrue(created.userId > 0);
        assertFalse(created.isGuest);
        assertEquals(created.userId, sessionManager.getActiveUserId());

        // Duplicate username should fail
        AtomicReference<String> dupError = new AtomicReference<>();
        CountDownLatch dupLatch = new CountDownLatch(1);
        userRepository.register("alex_mca", "Alex Two", "secret123", 0, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                dupLatch.countDown();
            }

            @Override
            public void onError(String message) {
                dupError.set(message);
                dupLatch.countDown();
            }
        });
        awaitWithMainLooper(dupLatch);
        assertNotNull(dupError.get());

        // Logout & bad login
        userRepository.logout();
        assertFalse(sessionManager.isLoggedIn());

        AtomicReference<String> badLoginErr = new AtomicReference<>();
        CountDownLatch badLatch = new CountDownLatch(1);
        userRepository.login("alex_mca", "wrongpass", new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                badLatch.countDown();
            }

            @Override
            public void onError(String message) {
                badLoginErr.set(message);
                badLatch.countDown();
            }
        });
        awaitWithMainLooper(badLatch);
        assertNotNull(badLoginErr.get());

        // Valid login
        AtomicReference<UserEntity> loggedIn = new AtomicReference<>();
        CountDownLatch okLatch = new CountDownLatch(1);
        userRepository.login("alex_mca", "secret123", new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                loggedIn.set(user);
                okLatch.countDown();
            }

            @Override
            public void onError(String message) {
                okLatch.countDown();
            }
        });
        awaitWithMainLooper(okLatch);
        assertNotNull(loggedIn.get());
        assertEquals("alex_mca", loggedIn.get().username);
    }

    @Test
    public void guestEntry_updateProfile_andDeleteAccountCascade() throws Exception {
        AtomicReference<UserEntity> guestRef = new AtomicReference<>();
        CountDownLatch guestLatch = new CountDownLatch(1);
        userRepository.continueAsGuest("QuickGuest", 3, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                guestRef.set(user);
                guestLatch.countDown();
            }

            @Override
            public void onError(String message) {
                guestLatch.countDown();
            }
        });
        awaitWithMainLooper(guestLatch);
        UserEntity guest = guestRef.get();
        assertNotNull(guest);
        assertTrue(guest.isGuest);

        // Update profile
        AtomicBoolean updated = new AtomicBoolean(false);
        CountDownLatch updLatch = new CountDownLatch(1);
        userRepository.updateProfile(guest.userId, "Updated Name", "Focus Bio", 4, (success, msg) -> {
            updated.set(success);
            updLatch.countDown();
        });
        awaitWithMainLooper(updLatch);
        assertTrue(updated.get());

        UserEntity reloaded = db.userDao().getByIdSync(guest.userId);
        assertNotNull(reloaded);
        assertEquals("Updated Name", reloaded.displayName);
        assertEquals(4, reloaded.avatarIndex);

        // Delete account
        AtomicBoolean deleted = new AtomicBoolean(false);
        CountDownLatch delLatch = new CountDownLatch(1);
        userRepository.deleteAccount(guest.userId, (success, msg) -> {
            deleted.set(success);
            delLatch.countDown();
        });
        awaitWithMainLooper(delLatch);
        assertTrue(deleted.get());
        assertNull(db.userDao().getByIdSync(guest.userId));
        assertFalse(sessionManager.isLoggedIn());
    }

    private void awaitWithMainLooper(CountDownLatch latch) throws InterruptedException {
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(5);
        while (latch.getCount() > 0 && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            latch.await(20, TimeUnit.MILLISECONDS);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("Timed out awaiting async callback", 0, latch.getCount());
    }
}
