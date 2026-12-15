package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.shared.security.AuthenticatedAccount;
import java.io.Serializable;
import java.util.UUID;

record AccountPrincipal(UUID accountId) implements AuthenticatedAccount, Serializable {}
