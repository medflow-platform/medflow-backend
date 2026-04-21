package com.medflow.insuranceservice.service.impl;

import com.medflow.insuranceservice.dto.BankAccountDto;
import com.medflow.insuranceservice.entity.BankAccount;
import com.medflow.insuranceservice.repository.BankAccountRepository;
import com.medflow.insuranceservice.service.BankAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepository bankAccountRepository;

    @Override
    public BankAccountDto addBankAccount(BankAccountDto dto) {
        // Optionnaly check if user already has a bank account. For now, allow overwrite or create
        Optional<BankAccount> existing = bankAccountRepository.findByUserId(dto.getUserId());
        BankAccount bankAccount = existing.orElse(new BankAccount());
        
        bankAccount.setIban(dto.getIban());
        bankAccount.setBankName(dto.getBankName());
        bankAccount.setAccountHolderName(dto.getAccountHolderName());
        bankAccount.setUserId(dto.getUserId());

        BankAccount saved = bankAccountRepository.save(bankAccount);
        return mapToDto(saved);
    }

    @Override
    public BankAccountDto getBankAccountByUserId(String userId) {
        BankAccount bankAccount = bankAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Bank account not found for user: " + userId));
        return mapToDto(bankAccount);
    }

    private BankAccountDto mapToDto(BankAccount entity) {
        return BankAccountDto.builder()
                .id(entity.getId())
                .iban(entity.getIban())
                .bankName(entity.getBankName())
                .accountHolderName(entity.getAccountHolderName())
                .userId(entity.getUserId())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
