package com.web.jobservice.repository;

import com.web.jobservice.dto.JobSearchCriteriaDto;
import com.web.jobservice.entity.Job;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Repository
@RequiredArgsConstructor
public class JobSearchRepositoryImpl implements JobSearchRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Job> searchJobs(JobSearchCriteriaDto criteria, Pageable pageable) {
        Query query = buildQuery(criteria);

        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), Job.class);
        if (total == 0) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        query.with(pageable);
        List<Job> content = mongoTemplate.find(query, Job.class);
        return new PageImpl<>(content, pageable, total);
    }

    Query buildQuery(JobSearchCriteriaDto criteria) {
        List<Criteria> filters = new ArrayList<>();

        if (criteria.getCompanyId() != null) {
            filters.add(Criteria.where("companyId").is(criteria.getCompanyId()));
        }
        if (criteria.getRecruiterId() != null) {
            filters.add(Criteria.where("recruiterId").is(criteria.getRecruiterId()));
        }
        if (criteria.getStatus() != null) {
            filters.add(Criteria.where("status").is(criteria.getStatus()));
        }
        if (criteria.getJobType() != null) {
            filters.add(Criteria.where("jobType").is(criteria.getJobType()));
        }
        if (hasText(criteria.getLocation())) {
            String escapedLocation = Pattern.quote(criteria.getLocation().trim());
            filters.add(Criteria.where("location").regex(escapedLocation, "i"));
        }
        if (hasText(criteria.getSearch())) {
            String escapedSearch = Pattern.quote(criteria.getSearch().trim());
            filters.add(new Criteria().orOperator(
                Criteria.where("title").regex(escapedSearch, "i"),
                Criteria.where("description").regex(escapedSearch, "i")
            ));
        }
        if (criteria.getSkills() != null && !criteria.getSkills().isEmpty()) {
            for (String skill : criteria.getSkills()) {
                if (hasText(skill)) {
                    String escapedSkill = "^" + Pattern.quote(skill.trim()) + "$";
                    filters.add(Criteria.where("requiredSkills").regex(escapedSkill, "i"));
                }
            }
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters.toArray(new Criteria[0])));
        }
        return query;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
