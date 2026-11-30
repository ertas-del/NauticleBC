package ca.nauticlebc.app.account

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountProblemTest {
    @Test
    fun firebaseErrorCodesMapToPlainProblems() {
        assertEquals(AccountProblem.BAD_EMAIL, AccountRepository.problemFor("ERROR_INVALID_EMAIL"))
        assertEquals(AccountProblem.WRONG_PASSWORD, AccountRepository.problemFor("ERROR_INVALID_LOGIN_CREDENTIALS"))
        assertEquals(AccountProblem.EMAIL_IN_USE, AccountRepository.problemFor("ERROR_EMAIL_ALREADY_IN_USE"))
        assertEquals(AccountProblem.NEEDS_RECENT_SIGN_IN, AccountRepository.problemFor("ERROR_REQUIRES_RECENT_LOGIN"))
        assertEquals(AccountProblem.OTHER, AccountRepository.problemFor("SOMETHING_NEW"))
        assertEquals(AccountProblem.OTHER, AccountRepository.problemFor(null))
    }
}
