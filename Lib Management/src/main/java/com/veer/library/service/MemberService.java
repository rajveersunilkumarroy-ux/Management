package com.veer.library.service;

import com.veer.library.dto.MemberRequest;
import com.veer.library.entity.Member;
import com.veer.library.exception.BusinessRuleException;
import com.veer.library.exception.ResourceNotFoundException;
import com.veer.library.repository.MemberRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public List<Member> getAll() {
        return memberRepository.findAll();
    }

    public Member getById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with id " + id));
    }

    public Member create(MemberRequest request) {
        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException("A member with email " + request.getEmail() + " already exists");
        }
        Member member = new Member(request.getName(), request.getEmail(), request.getPhone());
        return memberRepository.save(member);
    }
}
