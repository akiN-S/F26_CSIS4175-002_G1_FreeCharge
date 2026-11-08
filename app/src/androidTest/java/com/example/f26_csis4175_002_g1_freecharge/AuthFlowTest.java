package com.example.f26_csis4175_002_g1_freecharge;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.firebase.auth.FirebaseAuth;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/**
 * Device tests for local validation and navigation. No accounts are created.
 * Setup signs out the test device's current Firebase session.
 */
@RunWith(AndroidJUnit4.class)
public class AuthFlowTest {
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void launchSignedOut() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                FirebaseAuth.getInstance().signOut());
        scenario = ActivityScenario.launch(MainActivity.class);
    }

    @After
    public void closeActivity() {
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void welcomeOpensLoginAndBackReturnsToWelcome() {
        onView(withId(R.id.btnLogin)).perform(click());
        onView(withId(R.id.etEmail)).check(matches(isDisplayed()));
        pressBack();
        onView(withId(R.id.btnRegister)).check(matches(isDisplayed()));
    }

    @Test
    public void welcomeOpensRegistrationAndBackReturnsToWelcome() {
        openRegistration();
        onView(withId(R.id.etConfirmPassword)).check(matches(isDisplayed()));
        pressBack();
        onView(withId(R.id.btnLogin)).check(matches(isDisplayed()));
    }

    @Test
    public void loginRejectsEmptyEmail() {
        onView(withId(R.id.btnLogin)).perform(click());
        submit(R.id.btnLogin);
        assertError(R.id.etEmail, R.string.error_email);
    }

    @Test
    public void loginRejectsMalformedEmail() {
        onView(withId(R.id.btnLogin)).perform(click());
        enter(R.id.etEmail, "abc");
        submit(R.id.btnLogin);
        assertError(R.id.etEmail, R.string.error_email);
    }

    @Test
    public void loginRejectsEmptyPassword() {
        onView(withId(R.id.btnLogin)).perform(click());
        enter(R.id.etEmail, "test@example.com");
        submit(R.id.btnLogin);
        assertError(R.id.etPassword, R.string.error_password_required);
    }

    @Test
    public void registrationRejectsEmptyEmail() {
        openRegistration();
        submit(R.id.btnRegister);
        assertError(R.id.etEmail, R.string.error_email);
    }

    @Test
    public void registrationRejectsMalformedEmail() {
        openRegistration();
        enter(R.id.etEmail, "abc");
        submit(R.id.btnRegister);
        assertError(R.id.etEmail, R.string.error_email);
    }

    @Test
    public void registrationRejectsEmptyPassword() {
        openRegistration();
        enter(R.id.etEmail, "test@example.com");
        submit(R.id.btnRegister);
        assertError(R.id.etPassword, R.string.error_password_length);
    }

    @Test
    public void registrationRejectsShortPassword() {
        openRegistration();
        enter(R.id.etEmail, "test@example.com");
        enter(R.id.etPassword, "12345");
        submit(R.id.btnRegister);
        assertError(R.id.etPassword, R.string.error_password_length);
    }

    @Test
    public void registrationRejectsMismatchedConfirmation() {
        openRegistration();
        enter(R.id.etEmail, "test@example.com");
        enter(R.id.etPassword, "password123");
        enter(R.id.etConfirmPassword, "different123");
        submit(R.id.btnRegister);
        assertError(R.id.etConfirmPassword, R.string.error_password_mismatch);
        onView(withId(R.id.btnRegister)).check(matches(isEnabled()));
    }

    @Test
    public void registrationRejectsEmptyConfirmation() {
        openRegistration();
        enter(R.id.etEmail, "test@example.com");
        enter(R.id.etPassword, "password123");
        submit(R.id.btnRegister);
        assertError(R.id.etConfirmPassword, R.string.error_password_mismatch);
    }

    private void openRegistration() {
        onView(withId(R.id.btnRegister)).perform(click());
    }

    private void enter(int id, String value) {
        onView(withId(id)).perform(scrollTo(), replaceText(value), closeSoftKeyboard());
    }

    private void submit(int id) {
        onView(withId(id)).perform(scrollTo(), click());
    }

    private void assertError(int id, int stringId) {
        String message = InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getString(stringId);
        onView(withId(id)).check(matches(hasErrorText(message)));
    }
}
