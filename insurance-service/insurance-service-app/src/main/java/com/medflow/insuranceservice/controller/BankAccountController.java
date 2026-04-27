package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.BankAccountDto;
import com.medflow.insuranceservice.service.BankAccountService;
import com.medflow.insuranceservice.service.SmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/insurance/bank-accounts")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BankAccountController {

    private final BankAccountService bankAccountService;
    private final SmsService smsService;

    @PostMapping
    public ResponseEntity<BankAccountDto> addBankAccount(@RequestBody BankAccountDto dto) {
        BankAccountDto savedDto = bankAccountService.addBankAccount(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedDto);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<BankAccountDto> getBankAccountByUserId(@PathVariable String userId) {
        try {
            BankAccountDto dto = bankAccountService.getBankAccountByUserId(userId);
            return ResponseEntity.ok(dto);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /** Debug endpoint — test Twilio SMS directly */
    @GetMapping("/test-sms")
    public ResponseEntity<java.util.Map<String, String>> testSms(
            @RequestParam String phone) {
        return ResponseEntity.ok(smsService.testSend(phone));
    }
}

