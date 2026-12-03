package com.digitalfix.catalogo.kafka;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CatalogoKafkaProducerActorTest {

    @Test
    void prefersNameOverEmailAndSubject() {
        var authentication = authentication("user-123", "Maria Perez", "maria@example.com");

        assertEquals("Maria Perez", CatalogoKafkaProducer.resolverActor(authentication));
    }

    @Test
    void combinesGivenAndFamilyNameWhenNameClaimIsAbsent() {
        var jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("user-123")
                .claim("given_name", "Maria")
                .claim("family_name", "Perez")
                .claim("email", "maria@example.com")
                .build();

        assertEquals("Maria Perez", CatalogoKafkaProducer.resolverActor(authentication(jwt)));
    }

    @Test
    void fallsBackToEmailWhenNameIsAbsent() {
        var authentication = authentication("user-123", null, "maria@example.com");

        assertEquals("maria@example.com", CatalogoKafkaProducer.resolverActor(authentication));
    }

    @Test
    void fallsBackToSubjectWhenNameAndEmailAreAbsent() {
        var authentication = authentication("user-123", null, null);

        assertEquals("user-123", CatalogoKafkaProducer.resolverActor(authentication));
    }

    private JwtAuthenticationToken authentication(String subject, String name, String email) {
        var builder = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(subject);
        if (name != null) {
            builder.claim("name", name);
        }
        if (email != null) {
            builder.claim("email", email);
        }
        return authentication(builder.build());
    }

    private JwtAuthenticationToken authentication(Jwt jwt) {
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
