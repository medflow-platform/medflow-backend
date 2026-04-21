package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.BankAccountDto;

public interface BankAccountService {
    BankAccountDto addBankAccount(BankAccountDto dto);
    BankAccountDto getBankAccountByUserId(String userId);
}
