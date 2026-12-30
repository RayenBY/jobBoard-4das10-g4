package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import studentcardservice.service.WalletPassService;

@RestController
@RequestMapping("/api/cards/wallet")
@Tag(name = "Apple Wallet", description = "Download a card for the iPhone")
public class WalletController {

    private final WalletPassService walletPassService;

    public WalletController(WalletPassService walletPassService) {
        this.walletPassService = walletPassService;
    }

    @Operation(summary = "Download the Wallet pass of a card")
    @SecurityRequirements // no token needed
    @ApiResponse(responseCode = "200", description = "The pass file")
    @ApiResponse(responseCode = "404", description = "Card not found")
    @ApiResponse(responseCode = "503", description = "Wallet certificates are not installed")
    // Public: an iPhone opening a link sends no token, so the link holds a random code
    @GetMapping("/{serialNumber}")
    public ResponseEntity<byte[]> download(@PathVariable("serialNumber") String serialNumber) {
        byte[] pass = walletPassService.createPass(serialNumber);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.apple.pkpass")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=card.pkpass")
                .body(pass);
    }
}
