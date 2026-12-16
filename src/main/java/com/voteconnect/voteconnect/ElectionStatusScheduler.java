package com.voteconnect.voteconnect;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ElectionStatusScheduler {

    private final ElectionRepository electionRepository;

    public ElectionStatusScheduler(ElectionRepository electionRepository) {
        this.electionRepository = electionRepository;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void completeExpiredElections() {

        LocalDateTime currentTime = LocalDateTime.now();

        List<Election> elections = electionRepository.findAll();

        for (Election election : elections) {

            if ("ACTIVE".equals(election.getStatus())
                    && election.getEndDateTime() != null
                    && !election.getEndDateTime().isAfter(currentTime)) {

                election.setStatus("COMPLETED");

                electionRepository.save(election);

                System.out.println(
                        "Election automatically completed: "
                                + election.getTitle()
                );
            }
        }
    }
}