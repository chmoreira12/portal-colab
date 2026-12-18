package com.portalcolab.gateway;

import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.core.publisher.Mono;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTest {
    static final DisposableServer identity=stub("identity");
    static final DisposableServer employee=stub("employee");
    static final DisposableServer request=stub("request");
    static final DisposableServer notification=stub("notification");

    static DisposableServer stub(String service) {
        return HttpServer.create().host("127.0.0.1").port(0)
            .handle((req,res)->res.header("Content-Type","text/plain")
                .sendString(Mono.just(service+"|"+req.uri()+"|"+req.requestHeaders().get("Authorization"))))
            .bindNow();
    }
    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        registry.add("IDENTITY_SERVICE_URL",()->"http://127.0.0.1:"+identity.port());
        registry.add("EMPLOYEE_SERVICE_URL",()->"http://127.0.0.1:"+employee.port());
        registry.add("REQUEST_SERVICE_URL",()->"http://127.0.0.1:"+request.port());
        registry.add("NOTIFICATION_SERVICE_URL",()->"http://127.0.0.1:"+notification.port());
    }
    @LocalServerPort int port;
    WebTestClient client;
    @BeforeEach void setup() {
        client=WebTestClient.bindToServer().baseUrl("http://localhost:"+port).build();
    }
    @AfterAll static void stop() {
        identity.disposeNow(); employee.disposeNow(); request.disposeNow(); notification.disposeNow();
    }
    @Test void publicRoutesPreservePathAndBearer() {
        Map.of("/api/auth/me","identity","/api/admin/employees","employee",
            "/api/employees/team","employee","/api/requests/mine","request",
            "/api/admin/employees/summary","employee","/api/requests/mine/summary","request",
            "/api/requests/received/summary","request",
            "/api/notifications/unread-count","notification","/api/announcements","employee","/api/admin/announcements","employee").forEach((path,service)->
            client.get().uri(path).header("Authorization","Bearer sample")
                .exchange().expectStatus().isOk().expectBody(String.class)
                .isEqualTo(service+"|"+path+"|Bearer sample"));
    }
    @Test void documentRoutesAreExplicitlyExposed() {
        for(String path:new String[]{"/api/admin/employees/test/assignment","/api/admin/audit","/api/documents","/api/documents/document-id/download","/api/admin/documents"}) {
            client.get().uri(path).header("Authorization","Bearer sample").exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("employee|"+path+"|Bearer sample");
        }
    }
    @Test void internalRoutesAreNotExposed() {
        for(String path:new String[]{"/api/internal/accounts/test","/api/employees/request-context",
            "/api/admin/employees/test/link"}) {
            client.get().uri(path).exchange().expectStatus().isNotFound();
        }
    }
    @Test void corsAllowsConfiguredFrontendOnly() {
        client.options().uri("/api/requests").header("Origin","http://localhost:4200")
            .header("Access-Control-Request-Method","POST")
            .header("Access-Control-Request-Headers","authorization,content-type,idempotency-key")
            .exchange().expectStatus().isOk()
            .expectHeader().valueEquals("Access-Control-Allow-Origin","http://localhost:4200");
        client.options().uri("/api/requests").header("Origin","https://untrusted.example")
            .header("Access-Control-Request-Method","POST")
            .exchange().expectStatus().isForbidden();
    }
}
