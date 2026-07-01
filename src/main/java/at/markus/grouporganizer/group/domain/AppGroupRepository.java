package at.markus.grouporganizer.group.domain;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppGroupRepository extends JpaRepository<AppGroup, UUID> {
}
