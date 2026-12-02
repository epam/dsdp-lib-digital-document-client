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

import com.epam.digital.data.platform.dgtldcmnt.dto.DocumentReference;
import com.epam.digital.data.platform.dgtldcmnt.dto.DownloadDigitalDocumentDto;
import com.epam.digital.data.platform.dgtldcmnt.dto.SharedWithRequestDto;
import feign.Param;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Feign client for digital document service v1alpha REST API.
 * Provides declarative HTTP client methods for uploading and downloading documents
 * from remote digital document storage service.
 */
@FeignClient(
    name = "digital-document-service-v1alpha-client",
    url = "${digital-document-service.url}/v1alpha/documents")
public interface DigitalDocumentServiceV1AlphaRestClient {

  /**
   * Uploads a multipart document file to remote storage.
   * Sends file content with optional custom filename. Requires X-Access-Token header
   * for authentication. Returns metadata of uploaded document including generated ID,
   * checksum, content type, and size.
   *
   * @param file the multipart file to upload (PDF, PNG, JPG/JPEG, CSV, ASICs, P7S formats)
   * @param filename optional custom filename; if not provided, uses original filename from multipart file
   * @param headers HTTP headers including X-Access-Token for authentication
   * @return document metadata including generated ID, filename, content type, checksum, and size
   */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  DownloadDigitalDocumentDto upload(
      @Param("file") MultipartFile file,
      @RequestParam(value = "filename", required = false) String filename,
      @RequestHeader Map<String, String> headers,
      @RequestHeader (value = "Application-Id", required = false) String applicationId);

  /**
   * Downloads a document by its unique identifier from remote storage.
   * Retrieves document content and metadata. Requires X-Access-Token header
   * for authentication. Returns document as downloadable resource with appropriate
   * Content-Type and Content-Disposition headers.
   *
   * @param id the unique document identifier
   * @param headers HTTP headers including X-Access-Token for authentication
   * @return ResponseEntity containing document as downloadable resource with proper headers
   */
  @GetMapping("/{id}")
  ResponseEntity<Resource> download(
      @PathVariable("id") String id,
      @RequestHeader Map<String, String> headers);

  /**
   * Downloads a document by its unique identifier from internal storage with application ID validation.
   * For trusted system callers only. Validates that the document belongs to the specified application.
   * Requires X-Access-Token header for authentication and Application-Id header for validation.
   *
   * @param id the unique document identifier
   * @param headers HTTP headers including X-Access-Token for authentication
   * @param applicationId the application ID for ownership validation (required)
   * @return ResponseEntity containing document as downloadable resource with proper headers
   */
  @GetMapping("/internalapi/{id}")
  ResponseEntity<Resource> download(
      @PathVariable("id") String id,
      @RequestHeader Map<String, String> headers,
      @RequestHeader("Application-Id") String applicationId);

  /**
   * Validates submitted references against documents owned by the caller in the application.
   *
   * @param references submitted document identifiers and checksums
   * @param headers CSRF header and Cookie header containing only XSRF-TOKEN
   * @param applicationId trusted application identifier
   */
  @PostMapping("/internalapi/validate-references")
  void validateReferences(
      @RequestBody List<DocumentReference> references,
      @RequestHeader Map<String, String> headers,
      @RequestHeader("Application-Id") String applicationId);

  /**
   * Marks documents as shared with an external system.
   * For trusted system callers only. Updates document metadata to record that documents
   * have been shared with the specified system. Requires X-Access-Token header for authentication.
   *
   * @param requestDto request containing system ID and list of document IDs to mark as shared
   * @param headers HTTP headers including X-Access-Token for authentication
   */
  @PostMapping("/shared-with")
  void sharedWith(@RequestBody SharedWithRequestDto requestDto, @RequestHeader Map<String, String> headers);
}
