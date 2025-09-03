package Bajaj.placement;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class HiringFlowServiceImpl implements HiringFlowService {

    private final RestTemplate restTemplate;
    private final CandidateProps candidateProps;

    private static final String GENERATE_WEBHOOK_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    private static final String FALLBACK_SUBMIT_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

    public HiringFlowServiceImpl(CandidateProps candidateProps) {
        this.restTemplate = new RestTemplate();
        this.candidateProps = candidateProps;
    }

    @Override
    public void execute() {
        try {
            // 1. Generate webhook
            GenerateWebhookResponse response = callGenerateWebhook();

            String webhookUrl = (response.getWebhook() != null && !response.getWebhook().isBlank())
                    ? response.getWebhook()
                    : FALLBACK_SUBMIT_URL;

            String token = response.getAccessToken();
            if (token == null || token.isBlank()) {
                throw new IllegalStateException("No accessToken received");
            }

            // 2. Pick SQL (odd/even regNo last two digits)
            int lastTwo = parseLastTwoDigits(candidateProps.getRegNo());
            boolean isOdd = (lastTwo % 2 != 0);
            System.out.println("regNo=" + candidateProps.getRegNo() +
                    " → lastTwo=" + lastTwo + " → pick " + (isOdd ? "Question 1" : "Question 2"));

            // 3. Load your final SQL (hardcode or file)
            String finalSql = "SELECT * FROM your_table;"; // TODO replace with real answer
            Files.writeString(Path.of("final_query.txt"), finalSql);

            // 4. Submit
            submitFinalQuery(webhookUrl, token, finalSql);
            System.out.println("Submission completed.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private GenerateWebhookResponse callGenerateWebhook() {
        GenerateWebhookRequest body = new GenerateWebhookRequest(
                candidateProps.getName(),
                candidateProps.getRegNo(),
                candidateProps.getEmail()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GenerateWebhookRequest> entity = new HttpEntity<>(body, headers);

        ResponseEntity<GenerateWebhookResponse> response = restTemplate.exchange(
                GENERATE_WEBHOOK_URL, HttpMethod.POST, entity, GenerateWebhookResponse.class);

        return response.getBody();
    }

    private void submitFinalQuery(String url, String token, String finalSql) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        String json = "{\"finalQuery\":\"" + finalSql.replace("\"", "\\\"") + "\"}";
        HttpEntity<String> entity = new HttpEntity<>(json, headers);

        restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
    }

    private int parseLastTwoDigits(String regNo) {
        String digits = regNo.replaceAll("\\D", "");
        if (digits.length() >= 2) {
            return Integer.parseInt(digits.substring(digits.length() - 2));
        } else if (digits.length() == 1) {
            return Integer.parseInt(digits);
        }
        throw new IllegalArgumentException("regNo has no digits");
    }
}
