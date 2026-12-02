/*
 * Copyright 2023 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.dgtldcmnt.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.epam.digital.data.platform.dgtldcmnt.config.InternalApiRestClientConfig;
import com.epam.digital.data.platform.dgtldcmnt.dto.DocumentReference;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest(classes = DigitalDocumentServiceInternalApiRestClient.class)
@ContextConfiguration(classes = InternalApiRestClientConfig.class)
@EnableFeignClients(clients = DigitalDocumentServiceV1AlphaRestClient.class)
class DigitalDocumentServiceV1AlphaRestClientTest extends BaseTest {

  @Autowired
  DigitalDocumentServiceV1AlphaRestClient restClient;

  @Test
  void shouldSendCsrfPairWithDocumentReferenceValidation() {
    digitalDocumentService.stubFor(post(urlPathEqualTo("/v1alpha/documents/internalapi/validate-references"))
        .withHeader("Application-Id", equalTo("application"))
        .withHeader("X-XSRF-TOKEN", equalTo("csrf-header"))
        .withHeader("Cookie", equalTo("XSRF-TOKEN=csrf-cookie"))
        .withRequestBody(equalToJson("""
            [{"id":"document","checksum":"checksum"}]
            """))
        .willReturn(aResponse().withStatus(204)));

    restClient.validateReferences(List.of(new DocumentReference("document", "checksum")),
        Map.of("X-XSRF-TOKEN", "csrf-header", "Cookie", "XSRF-TOKEN=csrf-cookie"), "application");
  }
}
