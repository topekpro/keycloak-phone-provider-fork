package cc.coopersoft.keycloak.phone.providers.sender;

import cc.coopersoft.keycloak.phone.providers.constants.TokenCodeType;
import cc.coopersoft.keycloak.phone.providers.exception.MessageSendException;
import cc.coopersoft.keycloak.phone.providers.spi.FullSmsSenderAbstractService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.jboss.logging.Logger;
import org.keycloak.Config.Scope;
import org.keycloak.models.KeycloakSession;

public class WhatsappSmsSenderServiceProvider extends FullSmsSenderAbstractService {
    private static final Logger logger = Logger.getLogger(WhatsappSmsSenderServiceProvider.class);
    private static final String DEFAULT_API_VERSION = "v24.0";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final HttpClient httpClient;
    private final String endpointUrl;
    private final String accessToken;
    private final String templateName;
    private final String templateLanguage;

    WhatsappSmsSenderServiceProvider(KeycloakSession session, Scope config) {
        super(session);
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

        String apiVersion = normalizeApiVersion(config.get("api-version", DEFAULT_API_VERSION));
        String phoneNumberId = config.get("phone-number-id");
        this.accessToken = config.get("access-token");
        this.templateName = config.get("template-name");
        this.templateLanguage = config.get("template-language");
        this.endpointUrl = "https://graph.facebook.com/" + apiVersion + "/" + phoneNumberId + "/messages";
    }

    private static String normalizeApiVersion(String configuredVersion) {
        if (configuredVersion == null || configuredVersion.isBlank()) {
            return DEFAULT_API_VERSION;
        }
        String trimmed = configuredVersion.trim();
        return trimmed.startsWith("v") ? trimmed : "v" + trimmed;
    }

    @Override
    public void sendSmsMessage(TokenCodeType type, String phoneNumber, String code, int expires, String kind)
            throws MessageSendException {
        sendMessage(phoneNumber, code);
    }

    @Override
    public void sendMessage(String phoneNumber, String message) throws MessageSendException {
        logger.info("Send otp to " + phoneNumber + ", with message: " + message);

        try {
            String payload = buildTemplatePayload(phoneNumber, message);

            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(endpointUrl)).timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + accessToken).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload)).build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String responseBody = response.body();

            if (statusCode < 200 || statusCode >= 300) {
                logger.error("WhatsApp API error (" + statusCode + "): " + responseBody);
                throw new MessageSendException(statusCode, String.valueOf(statusCode), responseBody);
            }

            JsonNode root = OBJECT_MAPPER.readTree(responseBody);
            JsonNode messagesNode = root.path("messages");
            if (messagesNode.isArray()) {
                for (JsonNode msg : messagesNode) {
                    JsonNode idNode = msg.path("id");
                    JsonNode statusNode = msg.path("message_status");

                    String id = idNode.isValueNode() && !idNode.isNull() ? idNode.asText() : "";
                    String status = statusNode.isValueNode() && !statusNode.isNull() ? statusNode.asText() : "";
                    logger.info("message " + id + ": " + status);
                }
            }
        } catch (MessageSendException e) {
            throw e;
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            throw new MessageSendException(400, String.valueOf(400), e.getMessage());
        }
    }

    private String buildTemplatePayload(String phoneNumber, String message) throws Exception {
        ObjectNode root = OBJECT_MAPPER.createObjectNode();
        root.put("messaging_product", "whatsapp");
        root.put("to", phoneNumber);
        root.put("type", "template");

        ObjectNode template = root.putObject("template");
        template.put("name", templateName);

        ObjectNode language = template.putObject("language");
        language.put("code", templateLanguage);

        ArrayNode components = template.putArray("components");

        // Body parameter
        ObjectNode bodyComponent = components.addObject();
        bodyComponent.put("type", "body");
        ArrayNode bodyParams = bodyComponent.putArray("parameters");
        ObjectNode bodyTextParam = bodyParams.addObject();
        bodyTextParam.put("type", "text");
        bodyTextParam.put("text", message);

        // URL button parameter (index 0)
        ObjectNode buttonComponent = components.addObject();
        buttonComponent.put("type", "button");
        buttonComponent.put("sub_type", "url");
        buttonComponent.put("index", "0");
        ArrayNode buttonParams = buttonComponent.putArray("parameters");
        ObjectNode buttonTextParam = buttonParams.addObject();
        buttonTextParam.put("type", "text");
        buttonTextParam.put("text", message);

        return OBJECT_MAPPER.writeValueAsString(root);
    }

    @Override
    public void close() {
    }
}
