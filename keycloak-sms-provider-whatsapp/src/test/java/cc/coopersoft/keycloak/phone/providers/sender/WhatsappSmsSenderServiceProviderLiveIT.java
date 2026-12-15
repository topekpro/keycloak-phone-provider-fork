package cc.coopersoft.keycloak.phone.providers.sender;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.keycloak.Config.Scope;
import org.keycloak.models.KeycloakContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;

import cc.coopersoft.keycloak.phone.providers.constants.TokenCodeType;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WhatsappSmsSenderServiceProviderLiveIT {

    @Test
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_ACCESS_TOKEN", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_PHONE_NUMBER_ID", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_TEMPLATE_NAME", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_TEMPLATE_LANGUAGE", matches = ".+")
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_TEST_RECIPIENT", matches = ".+")
    void sendLiveTemplateMessage_viaGraphApi() {
        Map<String, String> values = new HashMap<>();
        values.put("access-token", System.getenv("WHATSAPP_ACCESS_TOKEN"));
        values.put("phone-number-id", System.getenv("WHATSAPP_PHONE_NUMBER_ID"));
        values.put("template-name", System.getenv("WHATSAPP_TEMPLATE_NAME"));
        values.put("template-language", System.getenv("WHATSAPP_TEMPLATE_LANGUAGE"));

        String apiVersion = System.getenv("WHATSAPP_API_VERSION");
        if (apiVersion != null && !apiVersion.isBlank()) {
            values.put("api-version", apiVersion);
        }

        Scope envScope = mock(Scope.class);
        when(envScope.get("access-token")).thenReturn(System.getenv("WHATSAPP_ACCESS_TOKEN"));
        when(envScope.get("phone-number-id")).thenReturn(System.getenv("WHATSAPP_PHONE_NUMBER_ID"));
        when(envScope.get("template-name")).thenReturn(System.getenv("WHATSAPP_TEMPLATE_NAME"));
        when(envScope.get("template-language")).thenReturn(System.getenv("WHATSAPP_TEMPLATE_LANGUAGE"));
        when(envScope.get("api-version", "v24.0"))
                .thenReturn(System.getenv().getOrDefault("WHATSAPP_API_VERSION", "v24.0"));

        KeycloakContext context = mock(KeycloakContext.class);

        RealmModel realm = mock(RealmModel.class);
        when(context.getRealm()).thenReturn(realm);

        KeycloakSession session = mock(KeycloakSession.class);
        when(session.getContext()).thenReturn(context);

        var factory = new WhatsappMessageSenderServiceProviderFactory();
        factory.init(envScope);

        var sender = factory.create(session);
        assertNotNull(sender);

        String recipientPhone = System.getenv("WHATSAPP_TEST_RECIPIENT");
        String testCode = System.getenv().getOrDefault("WHATSAPP_TEST_OTP", "898222");

        assertDoesNotThrow(() -> sender.sendSmsMessage(TokenCodeType.AUTH, recipientPhone, testCode, 300, "login"));
        sender.close();
        factory.close();
    }
}