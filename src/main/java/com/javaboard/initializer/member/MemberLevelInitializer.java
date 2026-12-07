package com.javaboard.initializer.member;

import com.javaboard.domain.member.MemberLevel;
import com.javaboard.repository.member.MemberLevelRepository;
import com.javaboard.service.member.level.MemberLevels;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.IntStream;

/** Seeds levels 1 to {@value MemberLevels#DEFAULT_HIGHEST} with their default names when there are none. */
@Component
public class MemberLevelInitializer implements ApplicationRunner {

    private final MemberLevelRepository levels;

    public MemberLevelInitializer(MemberLevelRepository levels) {
        this.levels = levels;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (levels.count() == 0) {
            levels.saveAll(IntStream.rangeClosed(MemberLevels.VISITOR, MemberLevels.DEFAULT_HIGHEST)
                    .mapToObj(level -> new MemberLevel(level, MemberLevels.defaultName(level))).toList());
        }
    }
}
