package demo.tsa;

import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class MockTsaController {

    private final MockTsaService tsaService;

    public MockTsaController(MockTsaService tsaService) {
        this.tsaService = tsaService;
    }

    @PostMapping(
            value = "/tsa",
            consumes = {"application/timestamp-query", MediaType.APPLICATION_OCTET_STREAM_VALUE},
            produces = "application/timestamp-reply"
    )
    public ResponseEntity<byte[]> timestamp(@RequestBody byte[] requestBytes,
                                            HttpServletRequest request
                                            ) throws Exception {
        try {

            
            byte[] response = tsaService.handleRequest(requestBytes);
System.out.println("timestamp"+RequestDebugUtil.dump(request));
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, "application/timestamp-reply")
                    .body(response);

        } catch (Exception e) {
            try {
                byte[] fail = tsaService.generateRejectedResponse(
                        PKIFailureInfo.badRequest,
                        "Invalid timestamp request: " + e.getMessage()
                );
                return ResponseEntity.badRequest()
                        .header(HttpHeaders.CONTENT_TYPE, "application/timestamp-reply")
                        .body(fail);
            } catch (Exception ex) {
                return ResponseEntity.internalServerError().build();
            }
        }

    }

    @GetMapping("/tsa/health")
    public String health() {
        System.out.print("health OK");
        return "OK";
    }
}