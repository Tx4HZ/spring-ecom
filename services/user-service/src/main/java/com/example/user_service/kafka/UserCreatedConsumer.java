package com.example.user_service.kafka;

import com.example.user_service.dto.UserCreatedEvent;
import com.example.user_service.entity.Role;
import com.example.user_service.entity.User;
import com.example.user_service.repository.UserRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserCreatedConsumer {
    private final UserRepository userRepository;

    public UserCreatedConsumer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @KafkaListener(topics = "user.created", groupId = "user-service", containerFactory = "kafkaListenerContainerFactory")
    public void consume(UserCreatedEvent event) {
        if (userRepository.existsById(event.getUserId())) return;

        var user = new User();
        user.setId(event.getUserId());
        user.setEmail(event.getEmail());
        user.setRoles(
                event.getRoles().stream()
                        .map(Role::valueOf)
                        .collect(Collectors.toSet())
        );
        userRepository.save(user);
    }
}
