package com.example.ticketmarketplace.ui.login

import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.AppError
import com.example.ticketmarketplace.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val authRepository = mockk<AuthRepository>()
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = LoginViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login with blank fields shows a validation error and never calls the repository`() = runTest {
        viewModel.onUsernameChange("")
        viewModel.onPasswordChange("")

        var onSuccessCalled = false
        viewModel.login { onSuccessCalled = true }

        assertEquals("Enter both username and password.", viewModel.uiState.value.errorMessage)
        assertFalse(onSuccessCalled)
        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    @Test
    fun `login on success clears loading and invokes onSuccess`() = runTest {
        viewModel.onUsernameChange("ada")
        viewModel.onPasswordChange("chartreuse")
        coEvery { authRepository.login("ada", "chartreuse") } returns ApiResult.Success(Unit)

        var onSuccessCalled = false
        viewModel.login { onSuccessCalled = true }

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(true, onSuccessCalled)
    }

    @Test
    fun `login trims the username before calling the repository`() = runTest {
        viewModel.onUsernameChange("  ada  ")
        viewModel.onPasswordChange("chartreuse")
        coEvery { authRepository.login("ada", "chartreuse") } returns ApiResult.Success(Unit)

        viewModel.login {}

        coVerify(exactly = 1) { authRepository.login("ada", "chartreuse") }
    }

    @Test
    fun `login on failure surfaces the repository's error message`() = runTest {
        viewModel.onUsernameChange("ada")
        viewModel.onPasswordChange("wrong")
        coEvery { authRepository.login("ada", "wrong") } returns ApiResult.Failure(AppError.Validation("Invalid username or password."))

        var onSuccessCalled = false
        viewModel.login { onSuccessCalled = true }

        assertEquals("Invalid username or password.", viewModel.uiState.value.errorMessage)
        assertFalse(onSuccessCalled)
    }
}
