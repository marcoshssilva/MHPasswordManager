package br.com.marcoshssilva.mhpasswordmanager.passwordservice.domain.entities;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@lombok.AllArgsConstructor
@lombok.NoArgsConstructor
@lombok.ToString
@lombok.Getter
@lombok.Setter
@lombok.Builder

@Entity
@Table(name = "users_buckets")
public class UserBucket implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @Column(nullable = false, length = 36)
    private String id;

    @Column(nullable = false, length = 40)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String encodedPublicKey;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String encryptedPrivateKeyWithPassword;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "last_update", nullable = false, columnDefinition = "TIMESTAMP")
    private LocalDateTime lastUpdate;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @lombok.Builder.Default
    @Column(name = "encrypt_key_algorithm", nullable = false, columnDefinition = "VARCHAR(50) DEFAULT 'AES-256-GCM'")
    private String encryptKeyAlgorithm = "AES-256-GCM";

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserBucket that = (UserBucket) o;
        return Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && Objects.equals(description, that.description)
                && Objects.equals(encodedPublicKey, that.encodedPublicKey)
                && Objects.equals(encryptedPrivateKeyWithPassword, that.encryptedPrivateKeyWithPassword)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(lastUpdate, that.lastUpdate)
                && Objects.equals(ownerName, that.ownerName)
                && Objects.equals(encryptKeyAlgorithm, that.encryptKeyAlgorithm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, description, encodedPublicKey, encryptedPrivateKeyWithPassword, createdAt, lastUpdate, ownerName, encryptKeyAlgorithm);
    }
}
