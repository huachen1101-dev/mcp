package com.example.mcp.server.mcp.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class McpResource {
    private String uri;
    private String name;
    private String description;
    
    @JsonProperty("mimeType")
    private String mimeType;
}

