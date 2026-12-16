
package com.voteconnect.voteconnect;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String registerUser(User newUser, List<String> selectedRoles) {

        String email = newUser.getEmail().trim().toLowerCase();

        List<String> validRoles = new ArrayList<>();

        for (String role : selectedRoles) {
            String normalized = role.trim().toUpperCase();

            if (!normalized.equals("VOTER")
                    && !normalized.equals("FAMILY")) {
                return "Please select valid roles.";
            }

            if (!validRoles.contains(normalized)) {
                validRoles.add(normalized);
            }
        }

        if (validRoles.isEmpty()) {
            return "Please select at least one role.";
        }

        User existingUser =
                userRepository.findByEmail(email).orElse(null);

        // Existing account: verify password before adding roles.
        if (existingUser != null) {

            if (!passwordEncoder.matches(
                    newUser.getPassword(),
                    existingUser.getPassword())) {

                return "An account already exists with this email. "
                        + "Please enter its existing password to add a role.";
            }

            List<String> currentRoles =
                    new ArrayList<>(existingUser.getRoles());

            boolean roleAdded = false;

            for (String role : validRoles) {
                if (!currentRoles.contains(role)) {
                    currentRoles.add(role);
                    roleAdded = true;
                }
            }

            if (!roleAdded) {
                return "Your account already has the selected role(s).";
            }

            existingUser.setRoles(currentRoles);
            userRepository.save(existingUser);

            return "New role added successfully! "
                    + "You can now use your existing account.";
        }

        // New account.
        newUser.setEmail(email);
        newUser.setRoles(validRoles);
        newUser.setPassword(
                passwordEncoder.encode(newUser.getPassword())
        );

        userRepository.save(newUser);

        return "Registration successful!";
    }

    public User authenticateUser(String email, String password) {

        User user = userRepository
                .findByEmail(email.trim().toLowerCase())
                .orElse(null);

        if (user == null) {
            return null;
        }

        if (passwordEncoder.matches(password, user.getPassword())) {
            return user;
        }

        return null;
    }

    public User updateProfile(
            Long userId,
            String fullName,
            String mobile) {

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return null;
        }

        user.setFullName(fullName);
        user.setMobile(mobile);

        return userRepository.save(user);
    }

    public User updatePassword(User user) {
        return userRepository.save(user);
    }
}
