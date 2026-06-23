package com.re.ex.repository;

import com.re.ex.entity.Token;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {
    Optional<Token> findByTokenValue(String tokenValue);

    @Query("""
        select t from Token t inner join t.employee e
        where e.id = :employeeId and (t.expired = false or t.revoked = false)
    """)
    List<Token> findAllActiveTokensByEmployee(Long employeeId);
}
