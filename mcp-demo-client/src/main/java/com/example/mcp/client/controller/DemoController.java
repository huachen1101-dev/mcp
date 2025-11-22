package com.example.mcp.client.controller;

import com.example.mcp.client.service.ClientRegistrationService;
import com.example.mcp.client.service.McpClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class DemoController {

    private static final Logger logger = LoggerFactory.getLogger(DemoController.class);
    
    private final ClientRegistrationService registrationService;
    private final McpClientService mcpClientService;
    private final ObjectMapper objectMapper;

    public DemoController(
            ClientRegistrationService registrationService,
            McpClientService mcpClientService,
            ObjectMapper objectMapper) {
        this.registrationService = registrationService;
        this.mcpClientService = mcpClientService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(Model model, Authentication authentication) {
        model.addAttribute("isAuthenticated", authentication != null && authentication.isAuthenticated());
        model.addAttribute("isRegistered", registrationService.isRegistered());
        
        if (registrationService.isRegistered()) {
            var regResponse = registrationService.getRegistrationResponse();
            model.addAttribute("clientId", regResponse.getClientId());
        }
        
        if (authentication != null && authentication.isAuthenticated()) {
            // Check if user has OAuth2 token (only OAuth2 login provides access tokens for MCP)
            boolean hasOAuth2Token = authentication instanceof OAuth2AuthenticationToken;
            model.addAttribute("hasOAuth2Token", hasOAuth2Token);
            
            if (hasOAuth2Token) {
                try {
                    Map<String, Object> tools = mcpClientService.listTools();
                    model.addAttribute("tools", tools.get("tools"));
                    
                    Map<String, Object> resources = mcpClientService.listResources();
                    model.addAttribute("resources", resources.get("resources"));
                } catch (Exception e) {
                    logger.error("Error fetching tools/resources", e);
                    model.addAttribute("error", "Failed to fetch tools/resources: " + e.getMessage());
                }
            } else {
                // User logged in via form login - no OAuth2 token available
                model.addAttribute("oauth2Required", true);
                model.addAttribute("error", "MCP resources require OAuth2 authentication. Please log in using OAuth2.");
            }
        }
        
        return "index";
    }

    @GetMapping("/api/tools")
    @ResponseBody
    public Map<String, Object> getTools() {
        try {
            return mcpClientService.listTools();
        } catch (Exception e) {
            logger.error("Error listing tools", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    @PostMapping("/api/tools/call")
    @ResponseBody
    public Map<String, Object> callTool(@RequestBody Map<String, Object> request) {
        try {
            String toolName = (String) request.get("toolName");
            @SuppressWarnings("unchecked")
            Map<String, Object> arguments = (Map<String, Object>) request.get("arguments");
            return mcpClientService.callTool(toolName, arguments);
        } catch (Exception e) {
            logger.error("Error calling tool", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    @GetMapping("/api/resources")
    @ResponseBody
    public Map<String, Object> getResources() {
        try {
            return mcpClientService.listResources();
        } catch (Exception e) {
            logger.error("Error listing resources", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    @GetMapping("/api/resources/read")
    @ResponseBody
    public Map<String, Object> readResource(@RequestParam String uri) {
        try {
            return mcpClientService.readResource(uri);
        } catch (Exception e) {
            logger.error("Error reading resource", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    @GetMapping("/registration-status")
    @ResponseBody
    public Map<String, Object> registrationStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("registered", registrationService.isRegistered());
        if (registrationService.isRegistered()) {
            var response = registrationService.getRegistrationResponse();
            status.put("clientId", response.getClientId());
        }
        return status;
    }
}

