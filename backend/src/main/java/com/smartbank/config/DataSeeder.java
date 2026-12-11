package com.smartbank.config;

import com.smartbank.entity.*;
import com.smartbank.enums.*;
import com.smartbank.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final AtmCardRepository atmCardRepository;
    private final TransactionRepository transactionRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final NotificationRepository notificationRepository;
    private final BankAnnouncementRepository announcementRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            AdminUserRepository adminUserRepository,
            CustomerRepository customerRepository,
            BankAccountRepository bankAccountRepository,
            AtmCardRepository atmCardRepository,
            TransactionRepository transactionRepository,
            BeneficiaryRepository beneficiaryRepository,
            NotificationRepository notificationRepository,
            BankAnnouncementRepository announcementRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
        this.customerRepository = customerRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.atmCardRepository = atmCardRepository;
        this.transactionRepository = transactionRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.notificationRepository = notificationRepository;
        this.announcementRepository = announcementRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("Seeding initial SmartBank demo accounts and announcements...");

        // Admin user
        User adminUser = new User();
        adminUser.setUsername("ADMIN001");
        adminUser.setEmail("admin@smartbank.edu");
        adminUser.setPasswordHash(passwordEncoder.encode("Admin@123"));
        adminUser.setRole(Role.ADMIN);
        adminUser = userRepository.save(adminUser);

        AdminUser adminProfile = new AdminUser();
        adminProfile.setUser(adminUser);
        adminProfile.setEmployeeId("ADMIN001");
        adminProfile.setFullName("Rajesh Kulkarni");
        adminProfile.setDepartment("Digital Banking Risk & Ops");
        adminProfile.setDesignation("Chief Operations Administrator");
        adminUserRepository.save(adminProfile);

        // Customer 1
        Customer c1 = createCustomerWithAccount(
                "SB100001", "aarav.sharma@smartbank.edu", "Customer@123",
                "Aarav Sharma", "9876543210", "42 MG Road, Bengaluru, Karnataka",
                LocalDate.of(1998, 5, 14), "ABCDE1234F",
                "401100001001", AccountType.SAVINGS, new BigDecimal("125400.00"),
                "4532000010001001", "1234"
        );

        // Customer 2
        Customer c2 = createCustomerWithAccount(
                "SB100002", "priya.nair@smartbank.edu", "Customer@123",
                "Priya Nair", "9123456789", "18 Marine Drive, Kochi, Kerala",
                LocalDate.of(1999, 9, 22), "FGHIJ5678K",
                "401100001002", AccountType.CURRENT, new BigDecimal("84200.00"),
                "4532000010001002", "4321"
        );

        // Saved beneficiary for Customer 1 -> Customer 2
        Beneficiary b1 = new Beneficiary();
        b1.setCustomer(c1);
        b1.setBeneficiaryName(c2.getFullName());
        b1.setAccountNumber("401100001002");
        b1.setBankName("SmartBank");
        b1.setIfscCode("SMRT0001001");
        b1.setNickname("Priya Business");
        b1.setVerified(true);
        beneficiaryRepository.save(b1);

        // Seed sample announcements
        BankAnnouncement a1 = new BankAnnouncement();
        a1.setTitle("SmartBank 24x7 Instant Transfers Live");
        a1.setContent("Zero-fee instant account-to-account transfers are available round the clock with real-time PIN protection.");
        a1.setSeverity("INFO");
        announcementRepository.save(a1);

        BankAnnouncement a2 = new BankAnnouncement();
        a2.setTitle("Security Reminder: Never Share Your ATM PIN");
        a2.setContent("SmartBank officials never request your password, OTP, or 4-digit ATM PIN. Report suspicious activity via Support.");
        a2.setSeverity("WARNING");
        announcementRepository.save(a2);

        log.info("SmartBank demo data seeded successfully.");
    }

    private Customer createCustomerWithAccount(
            String customerId, String email, String rawPassword,
            String fullName, String phone, String address,
            LocalDate dob, String pan,
            String accountNumber, AccountType type, BigDecimal balance,
            String cardNumber, String rawPin) {
        User user = new User();
        user.setUsername(customerId);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(Role.CUSTOMER);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setCustomerId(customerId);
        customer.setFullName(fullName);
        customer.setPhone(phone);
        customer.setAddress(address);
        customer.setDateOfBirth(dob);
        customer.setPanNumber(pan);
        customer = customerRepository.save(customer);

        BankAccount account = new BankAccount();
        account.setCustomer(customer);
        account.setAccountNumber(accountNumber);
        account.setAccountType(type);
        account.setBalance(balance);
        account.setStatus(AccountStatus.ACTIVE);
        account = bankAccountRepository.save(account);

        AtmCard card = new AtmCard();
        card.setAccount(account);
        card.setCardNumber(cardNumber);
        card.setCardHolderName(fullName.toUpperCase());
        card.setExpiryDate("12/31");
        card.setPinHash(passwordEncoder.encode(rawPin));
        card.setPinSet(true);
        card.setCardStatus(CardStatus.ACTIVE);
        atmCardRepository.save(card);

        Transaction initial = new Transaction();
        initial.setTransactionRef("SBSEED" + accountNumber.substring(8));
        initial.setAccount(account);
        initial.setTransactionType(TransactionType.DEPOSIT);
        initial.setDirection(TransactionDirection.CREDIT);
        initial.setAmount(balance);
        initial.setBalanceAfter(balance);
        initial.setRemarks("Opening Account Balance");
        initial.setChannel(TransactionChannel.WEB);
        initial.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(initial);

        Notification welcome = new Notification();
        welcome.setUser(user);
        welcome.setTitle("Welcome to SmartBank Digital");
        welcome.setMessage("Your " + type + " account (" + accountNumber + ") and ATM card are active.");
        welcome.setCategory(NotificationCategory.SYSTEM);
        notificationRepository.save(welcome);

        return customer;
    }
}
