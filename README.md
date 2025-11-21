# MCP Client Self-Registration and OAuth Demo

This project demonstrates an MCP (Model Context Protocol) client that self-registers to an MCP server using OAuth 2.0 Dynamic Client Registration (RFC 7591), then uses the negotiated `client_id` for OAuth 2.1 Authorization Code flow with PKCE.

## Architecture Overview

The demo consists of two Spring Boot applications:

1. **MCP Server** (`mcp-demo-server`) - Handles client registration, OAuth authorization, and exposes MCP tools/resources
2. **MCP Client** (`mcp-demo-client`) - Self-registers with server, handles OAuth flow for users, and interacts with MCP server

## Technology Stack

- **Java** 25
- **Spring Boot** 3.4.1
- **Spring Security** with OAuth2 Authorization Server and Client support
- **JSON-RPC 2.0** (MCP protocol foundation)
- **Thymeleaf** (for web UI)
- **Gradle** 8.11.1 (for dependency management)

## Features

### Server Features

- OAuth2 Authorization Server with PKCE support
- Dynamic Client Registration (RFC 7591) endpoint
- MCP protocol implementation (JSON-RPC 2.0)
- Demo tools: `calculate`, `lookup_user`, `reverse_string`
- Demo resources: `user_profile`, `system_status`
- Secure endpoints with OAuth2 Resource Server

### Client Features

- Automatic self-registration on startup
- Dynamic OAuth2 client configuration
- OAuth 2.1 Authorization Code flow with PKCE
- Web UI for interacting with MCP tools and resources
- Real-time tool execution and resource viewing

## Getting Started

### Prerequisites

- JDK 25
- Gradle 8.11.1 or higher (or use the included Gradle Wrapper)

### Running the Server

1. Navigate to the server directory:
   ```bash
   cd mcp-demo-server
   ```

2. Build and run the server:
   ```bash
   ../gradlew bootRun
   ```
   
   Or from the root directory:
   ```bash
   ./gradlew :mcp-demo-server:bootRun
   ```

   The server will start on `http://localhost:8080`

3. Default credentials for OAuth login:
   - Username: `user`
   - Password: `password`

### Running the Client

1. In a new terminal, navigate to the project root:
   ```bash
   cd /path/to/mcp-demo
   ```

2. Build and run the client:
   ```bash
   ./gradlew :mcp-demo-client:bootRun
   ```
   
   Or from the client directory:
   ```bash
   cd mcp-demo-client
   ../gradlew bootRun
   ```

   The client will start on `http://localhost:8081`

3. On startup, the client will automatically register itself with the server.

4. Open your browser and navigate to `http://localhost:8081`

## Usage

### Workflow

1. **Client Startup**: The client automatically sends a Dynamic Client Registration request to the server's `/register` endpoint.

2. **Registration**: The server responds with `client_id` and `client_secret`, which the client stores for OAuth flows.

3. **User Authorization**: When you access the client web UI and click login, you'll be redirected to the server's OAuth authorization endpoint.

4. **Login**: Log in with the default credentials (`user`/`password`).

5. **Token Exchange**: After successful login, the client exchanges the authorization code for an access token.

6. **MCP Interaction**: The client can now make authenticated requests to the MCP server to:
   - List available tools
   - Execute tools
   - List available resources
   - Read resources

### Using the Web UI

1. **Registration Status**: Check if the client has successfully registered with the server.

2. **Authentication**: Click "Login with OAuth2" to start the OAuth flow.

3. **Tools**: After authentication, you'll see available tools. Fill in the required parameters and click "Execute" to run them.

4. **Resources**: View available resources and click "Read Resource" to fetch their content.

### API Endpoints

#### Server Endpoints

- `POST /register` - Dynamic Client Registration (RFC 7591)
- `GET /.well-known/oauth-authorization-server` - OAuth2 Authorization Server Metadata (RFC 8414)
- `GET /oauth2/authorize` - OAuth2 Authorization Endpoint
- `POST /oauth2/token` - OAuth2 Token Endpoint
- `POST /mcp` - MCP Protocol Endpoint (JSON-RPC 2.0)

#### Client Endpoints

- `GET /` - Main web UI
- `GET /api/tools` - List available tools
- `POST /api/tools/call` - Execute a tool
- `GET /api/resources` - List available resources
- `GET /api/resources/read?uri={uri}` - Read a resource

## Project Structure

```
.
├── mcp-demo-server/
│   ├── src/main/java/com/example/mcp/server/
│   │   ├── config/
│   │   │   └── OAuth2ServerConfig.java
│   │   ├── controller/
│   │   │   ├── AuthorizationServerMetadataController.java
│   │   │   ├── ClientRegistrationController.java
│   │   │   └── McpServerController.java
│   │   ├── mcp/
│   │   │   ├── model/
│   │   │   └── service/
│   │   ├── model/
│   │   └── service/
│   └── pom.xml
├── mcp-demo-client/
│   ├── src/main/java/com/example/mcp/client/
│   │   ├── config/
│   │   │   └── OAuth2ClientConfig.java
│   │   ├── controller/
│   │   │   └── DemoController.java
│   │   ├── mcp/
│   │   │   └── model/
│   │   ├── model/
│   │   └── service/
│   ├── src/main/resources/
│   │   └── templates/
│   └── pom.xml
└── README.md
```

## When and How to Use This Approach

### When to Use

- Building AI applications that need secure, standardized integration with external tools
- Implementing multi-tenant systems where clients need dynamic registration
- Creating federated MCP server networks
- Scenarios requiring OAuth2-based authorization for MCP resources
- Systems where manual client pre-registration is not desirable

### How It Works

1. **Client Startup**: Client sends DCR request to server's `/register` endpoint with client metadata (redirect URIs, grant types, scopes, etc.).

2. **Registration**: Server validates the request, generates `client_id` and `client_secret`, stores the client registration, and returns credentials to the client.

3. **User Authorization**: Client redirects user to server's `/oauth2/authorize` endpoint with the registered `client_id` and PKCE parameters.

4. **Token Exchange**: After user authentication, server redirects back with authorization code. Client exchanges code for access token using `client_id` and `client_secret`.

5. **MCP Communication**: Client sends authenticated MCP JSON-RPC requests to `/mcp` endpoint with Bearer token in Authorization header.

6. **Resource Access**: Server validates token and processes MCP requests (tools execution, resource reading, etc.).

### Benefits

- **No Manual Pre-registration**: Clients can register themselves without administrator intervention
- **Standardized Security**: Uses OAuth 2.1 with PKCE for secure authorization flows
- **Dynamic Scalability**: New clients can be added without server configuration changes
- **Interoperability**: Follows MCP and OAuth standards for ecosystem compatibility
- **Flexibility**: Supports multiple clients with different configurations

### Security Considerations

- **PKCE**: Required by OAuth 2.1 and MCP specification - prevents authorization code interception
- **Client Secret Storage**: In production, use secure vault (e.g., HashiCorp Vault, AWS Secrets Manager)
- **HTTPS**: Always use HTTPS in production for secure communication
- **Token Validation**: Server validates all tokens before processing MCP requests
- **Scope-based Access**: Resources and tools can be restricted based on OAuth scopes

## Demo Tools

The server provides three demo tools:

1. **calculate** - Performs basic mathematical operations (add, subtract, multiply, divide)
2. **lookup_user** - Looks up user information by user ID
3. **reverse_string** - Reverses a given string

## Demo Resources

The server provides two demo resources:

1. **user_profile** (`mcp://demo/user_profile`) - Current authenticated user's profile information
2. **system_status** (`mcp://demo/system_status`) - Current system status and health information

## Troubleshooting

### Client Registration Fails

- Ensure the server is running on `http://localhost:8080`
- Check that the server's `/register` endpoint is accessible
- Verify network connectivity between client and server

### OAuth Flow Fails

- Ensure you're using the correct default credentials (`user`/`password`)
- Check that the redirect URI in client registration matches the configured redirect URI
- Verify that PKCE is enabled (should be automatic with Spring Security)

### MCP Requests Fail

- Ensure you've completed the OAuth login flow
- Check that your access token is valid and not expired
- Verify that the server's `/mcp` endpoint is properly secured and accessible

## Development

### Building from Source

```bash
# Build all projects
./gradlew build

# Build server only
./gradlew :mcp-demo-server:build

# Build client only
./gradlew :mcp-demo-client:build
```

### Running Tests

```bash
# Run all tests
./gradlew test

# Server tests only
./gradlew :mcp-demo-server:test

# Client tests only
./gradlew :mcp-demo-client:test
```

## License

This is a demonstration project. Use it as a reference for implementing MCP with OAuth2 Dynamic Client Registration.

## References

- [Model Context Protocol Specification](https://modelcontextprotocol.io/specification)
- [OAuth 2.0 Dynamic Client Registration (RFC 7591)](https://tools.ietf.org/html/rfc7591)
- [OAuth 2.1 Authorization Code Flow](https://oauth.net/2.1/)
- [Spring Authorization Server](https://docs.spring.io/spring-authorization-server/docs/current/reference/html/)
- [Spring OAuth2 Client](https://docs.spring.io/spring-security/reference/servlet/oauth2/client/index.html)

