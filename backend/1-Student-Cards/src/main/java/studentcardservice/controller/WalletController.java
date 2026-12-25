package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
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
    // TODO with Keycloak: only the card's owner or an admin may download it
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@PathVariable("id") Long id) {
        byte[] pass = walletPassService.createPass(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.apple.pkpass")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=card.pkpass")
                .body(pass);
    }
}
