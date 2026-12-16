package com.voteconnect.voteconnect;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface VoteRepository extends JpaRepository<Vote, Long> {

    boolean existsByVoter_IdAndElection_Id(
            Long voterId,
            Long electionId
    );

    long countByElection_Id(Long electionId);

    long countByCandidate_Id(Long candidateId);

    @Transactional
    void deleteByElection_Id(Long electionId);
}