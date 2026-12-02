/*
 * Copyright 2026 EPAM Systems.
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

package com.epam.digital.data.platform.dgtldcmnt.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request DTO for sharing documents with an external system.
 * Contains the system identifier and list of document IDs to be shared.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SharedWithRequestDto {
  
  /**
   * The identifier of the external system to share documents with.
   */
  @NotBlank(message = "System ID is required")
  private String systemId;
  
  /**
   * List of document IDs to be shared with the external system.
   */
  @NotEmpty(message = "File IDs list cannot be empty")
  private List<String> fileIds;
}

