package br.com.nexthub.service.storage;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SupabaseStorageServiceTests {
    @Test
    void uploadsToTheBucketObjectEndpointUsingPost() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        SupabaseStorageService storage = new SupabaseStorageService(
                builder,
                "https://project-ref.supabase.co/",
                "nexthub-resumes",
                "test-service-key");
        byte[] content = "%PDF-test".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        String storagePath = "resumes/resume id.pdf";

        server.expect(requestTo(
                        "https://project-ref.supabase.co/storage/v1/object/nexthub-resumes/resumes/resume%20id.pdf"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", "test-service-key"))
                .andExpect(header("Authorization", "Bearer test-service-key"))
                .andExpect(header("x-upsert", "false"))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(content))
                .andRespond(withSuccess());

        assertThat(storage.store(storagePath, content, MediaType.APPLICATION_PDF_VALUE))
                .isEqualTo(storagePath);

        server.verify();
    }

    @Test
    void rejectsSupabaseUrlThatAlreadyContainsAnApiPath() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                new SupabaseStorageService(
                        RestClient.builder(),
                        "https://project-ref.supabase.co/storage/v1",
                        "nexthub-resumes",
                        "test-service-key"));
    }
}
