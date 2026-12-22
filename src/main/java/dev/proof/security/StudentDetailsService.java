package dev.proof.security;

import dev.proof.repository.StudentAccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class StudentDetailsService implements UserDetailsService {
    private final StudentAccountRepository students;

    public StudentDetailsService(StudentAccountRepository students) {
        this.students = students;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return students.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No student account exists for that email."));
    }
}
