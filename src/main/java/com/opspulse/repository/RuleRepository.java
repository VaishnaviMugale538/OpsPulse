package com.opspulse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.opspulse.entity.Rule;
import com.opspulse.enums.RuleType;

public interface RuleRepository extends JpaRepository<Rule,Long>{
	List<Rule>findByEnabledTrue();
	List<Rule>findByRuleTypeAndEnabledTrue(RuleType ruleType);
	long countByEnabledTrue();
}


