package fr.rctarascon.platform.identity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class PublicAuthController {

    private final PublicRegistrationService registration;
    private final EmailVerificationService emailVerification;
    private final AccountActivationService accountActivation;

    PublicAuthController(
            PublicRegistrationService registration,
            EmailVerificationService emailVerification,
            AccountActivationService accountActivation) {
        this.registration = registration;
        this.emailVerification = emailVerification;
        this.accountActivation = accountActivation;
    }

    @GetMapping("/csrf")
    CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getToken(), token.getHeaderName(), token.getParameterName());
    }

    @PostMapping("/register")
    ResponseEntity<PublicRegistrationService.RegistrationReceipt> register(
            @Valid @RequestBody RegistrationRequest request) {
        var receipt = registration.register(new PublicRegistrationService.RegisterAccountCommand(
                request.firstName(),
                request.lastName(),
                request.birthDate(),
                request.email(),
                request.password()));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(receipt);
    }

    @PostMapping("/email-verification/confirm")
    ResponseEntity<Void> confirmEmail(@Valid @RequestBody TokenRequest request) {
        emailVerification.confirm(request.token());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/account-activation/confirm")
    ResponseEntity<Void> activateAccount(@Valid @RequestBody ActivationRequest request) {
        accountActivation.activate(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }

    record RegistrationRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotNull @Past LocalDate birthDate,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 12, max = 128) String password) {}

    record TokenRequest(@NotBlank @Size(max = 256) String token) {}

    record ActivationRequest(
            @NotBlank @Size(max = 256) String token,
            @NotBlank @Size(min = 12, max = 128) String password) {}

    record CsrfResponse(String token, String headerName, String parameterName) {}
}
