package com.exam.specification;

import org.springframework.data.jpa.domain.Specification;

import com.exam.entity.Candidate;

public class CandidateSpecification {

    public static Specification<Candidate> hasCourse(String course) {
        return (root, query, cb) ->
                course == null || course.isEmpty()
                        ? null
                        : cb.equal(root.get("course"), course);
    }

    public static Specification<Candidate> hasExamCenter(String examCenter) {
        return (root, query, cb) ->
                examCenter == null || examCenter.isEmpty()
                        ? null
                        : cb.equal(root.get("examCenter"), examCenter);
    }

    public static Specification<Candidate> hasExamName(String examName) {
        return (root, query, cb) ->
                examName == null || examName.isEmpty()
                        ? null
                        : cb.equal(root.get("examName"), examName);
    }
}