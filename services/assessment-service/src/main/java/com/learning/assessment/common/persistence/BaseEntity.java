package com.learning.assessment.common.persistence;

import com.learning.assessment.common.exception.BusinessException;
import com.learning.assessment.common.exception.CommonErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  @CreatedDate
  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  @LastModifiedDate
  @Column(nullable = false)
  private Instant updatedAt;

  @Version
  @Column(nullable = false)
  private long version;

  /** Raises the version of a record whose own columns stay the same but whose parts change. */
  protected void markChanged(Instant now) {
    updatedAt = now;
  }

  /** Rejects an edit that was based on an older copy of this record. */
  public void requireVersion(long expected) {
    if (version != expected) {
      throw new BusinessException(CommonErrorCode.VERSION_CONFLICT);
    }
  }
}
