package com.banking.transaction_api.service;

import com.banking.transaction_api.model.Transaction;
import com.banking.transaction_api.model.Transaction.TransactionType;
import com.banking.transaction_api.model.User;
import com.banking.transaction_api.repository.TransactionRepository;
import com.banking.transaction_api.repository.UserRepository;
import com.banking.transaction_api.security.JwtUtil;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserRepository userRepository,
                       TransactionRepository transactionRepository,
                       @Lazy PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPassword(), new ArrayList<>());
    }

    public String register(String fullName, String email, String password) {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered!");
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setBalance(BigDecimal.ZERO);
        userRepository.save(user);
        return jwtUtil.generateToken(email);
    }

    public String login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Invalid email or password!"));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid email or password!");
        }
        return jwtUtil.generateToken(email);
    }

    public User deposit(String email, BigDecimal amount) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        user.setBalance(user.getBalance().add(amount));
        userRepository.save(user);
        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setType(TransactionType.DEPOSIT);
        tx.setAmount(amount);
        tx.setDescription("Deposit");
        transactionRepository.save(tx);
        return user;
    }

    public User withdraw(String email, BigDecimal amount) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        if (user.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance!");
        }
        user.setBalance(user.getBalance().subtract(amount));
        userRepository.save(user);
        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setType(TransactionType.WITHDRAWAL);
        tx.setAmount(amount);
        tx.setDescription("Withdrawal");
        transactionRepository.save(tx);
        return user;
    }

    public BigDecimal getBalance(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        return user.getBalance();
    }

    public List<Transaction> getHistory(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        return transactionRepository.findByUserOrderByCreatedAtDesc(user);
    }
}