-- V5__seed_data.sql
-- Seeds 2 users, 3 metadata objects, and 4-5 versions each with
-- realistic Salesforce-flavoured JSON payloads.

-- ---------------------------------------------------------------
-- Users  (passwords are BCrypt of "password123" and "admin123")
-- ---------------------------------------------------------------
INSERT INTO app_users (username, email, password_hash, role) VALUES
    ('admin',   'admin@autorabit.com',  '$2a$12$wNMhv0jlnS1z6K5tXn7o9.Rg1fX4uVUFhXPKrXrYxZxOKlfNzCZX2', 'ADMIN'),
    ('devuser', 'dev@autorabit.com',    '$2a$12$wNMhv0jlnS1z6K5tXn7o9.Rg1fX4uVUFhXPKrXrYxZxOKlfNzCZX2', 'USER');

-- ---------------------------------------------------------------
-- Metadata Objects
-- ---------------------------------------------------------------
INSERT INTO metadata_objects (id, namespace, type, name, description, created_by) VALUES
    ('a1b2c3d4-0001-0001-0001-000000000001', 'salesforce', 'FieldDefinition',  'Account.AnnualRevenue',  'Annual revenue field on Account object',  'admin'),
    ('a1b2c3d4-0002-0002-0002-000000000002', 'salesforce', 'PageLayout',       'Account-Account Layout', 'Default Account page layout',            'admin'),
    ('a1b2c3d4-0003-0003-0003-000000000003', 'workflow',   'WorkflowRule',     'Lead.AutoAssign',        'Auto-assignment rule for incoming Leads', 'devuser');

-- ---------------------------------------------------------------
-- Versions for Account.AnnualRevenue (FieldDefinition)
-- ---------------------------------------------------------------
INSERT INTO metadata_versions (object_id, version_number, payload, checksum, change_summary, created_by) VALUES
('a1b2c3d4-0001-0001-0001-000000000001', 1,
 '{"apiName":"AnnualRevenue","dataType":"Currency","description":"Annual revenue of the account","externalId":false,"label":"Annual Revenue","length":18,"precision":18,"required":false,"scale":0,"trackHistory":false,"unique":false}',
 'seed-checksum-field-v1', 'Initial field definition', 'admin'),

('a1b2c3d4-0001-0001-0001-000000000001', 2,
 '{"apiName":"AnnualRevenue","dataType":"Currency","description":"Annual revenue of the account — updated for reporting","externalId":false,"label":"Annual Revenue","length":18,"precision":18,"required":false,"scale":2,"trackHistory":true,"unique":false}',
 'seed-checksum-field-v2', 'Enable history tracking; increase decimal scale to 2', 'devuser'),

('a1b2c3d4-0001-0001-0001-000000000001', 3,
 '{"apiName":"AnnualRevenue","dataType":"Currency","description":"Annual revenue of the account — updated for reporting","externalId":false,"label":"Annual Revenue (USD)","length":18,"precision":18,"required":true,"scale":2,"trackHistory":true,"unique":false}',
 'seed-checksum-field-v3', 'Make field required; rename label to indicate currency', 'admin'),

('a1b2c3d4-0001-0001-0001-000000000001', 4,
 '{"apiName":"AnnualRevenue","dataType":"Currency","description":"Annual revenue of the account — updated for reporting","externalId":false,"formula":null,"label":"Annual Revenue (USD)","length":18,"precision":18,"required":true,"scale":2,"trackHistory":true,"unique":false}',
 'seed-checksum-field-v4', 'Add formula field to schema for future use', 'devuser');

-- ---------------------------------------------------------------
-- Versions for Account-Account Layout (PageLayout)
-- ---------------------------------------------------------------
INSERT INTO metadata_versions (object_id, version_number, payload, checksum, change_summary, created_by) VALUES
('a1b2c3d4-0002-0002-0002-000000000002', 1,
 '{"layoutSections":[{"columns":2,"fields":["Name","Phone","Website","Industry"],"heading":"Account Information","style":"TwoColumnsTopToBottom"},{"columns":1,"fields":["Description"],"heading":"Additional Info","style":"OneColumn"}],"name":"Account Layout","showRunAssignmentRulesCheckbox":false,"showSubmitAndAttachButton":false}',
 'seed-checksum-layout-v1', 'Initial layout', 'admin'),

('a1b2c3d4-0002-0002-0002-000000000002', 2,
 '{"layoutSections":[{"columns":2,"fields":["Name","Phone","Website","Industry","AnnualRevenue"],"heading":"Account Information","style":"TwoColumnsTopToBottom"},{"columns":1,"fields":["Description","SLA__c"],"heading":"Additional Info","style":"OneColumn"}],"name":"Account Layout","showRunAssignmentRulesCheckbox":false,"showSubmitAndAttachButton":true}',
 'seed-checksum-layout-v2', 'Add AnnualRevenue and SLA custom field; enable submit button', 'devuser'),

('a1b2c3d4-0002-0002-0002-000000000002', 3,
 '{"layoutSections":[{"columns":2,"fields":["Name","Phone","Website","Industry","AnnualRevenue","Rating"],"heading":"Account Information","style":"TwoColumnsTopToBottom"},{"columns":2,"fields":["Description","SLA__c","CustomerPriority__c","NumberofLocations__c"],"heading":"Additional Info","style":"TwoColumnsTopToBottom"}],"name":"Account Layout","showRunAssignmentRulesCheckbox":true,"showSubmitAndAttachButton":true}',
 'seed-checksum-layout-v3', 'Add Rating field; expand Additional Info section to 2 columns', 'admin'),

('a1b2c3d4-0002-0002-0002-000000000002', 4,
 '{"layoutSections":[{"columns":2,"fields":["Name","Phone","Website","Industry","AnnualRevenue","Rating"],"heading":"Account Information","style":"TwoColumnsTopToBottom"},{"columns":2,"fields":["Description","SLA__c","CustomerPriority__c","NumberofLocations__c"],"heading":"Additional Info","style":"TwoColumnsTopToBottom"},{"columns":1,"fields":["LastActivityDate","LastModifiedDate","CreatedDate"],"heading":"Audit","style":"OneColumn"}],"name":"Account Layout","showRunAssignmentRulesCheckbox":true,"showSubmitAndAttachButton":true}',
 'seed-checksum-layout-v4', 'Add Audit section with date fields', 'devuser'),

('a1b2c3d4-0002-0002-0002-000000000002', 5,
 '{"layoutSections":[{"columns":2,"fields":["Name","Phone","Website","Industry","AnnualRevenue","Rating"],"heading":"Account Information","style":"TwoColumnsTopToBottom"},{"columns":2,"fields":["Description","SLA__c","CustomerPriority__c","NumberofLocations__c"],"heading":"Additional Info","style":"TwoColumnsTopToBottom"},{"columns":1,"fields":["LastActivityDate","LastModifiedDate","CreatedDate"],"heading":"Audit","style":"OneColumn"}],"name":"Account Layout v2","showRunAssignmentRulesCheckbox":true,"showSubmitAndAttachButton":true,"version":"2.0"}',
 'seed-checksum-layout-v5', 'Bump layout version label to 2.0', 'admin');

-- ---------------------------------------------------------------
-- Versions for Lead.AutoAssign (WorkflowRule)
-- ---------------------------------------------------------------
INSERT INTO metadata_versions (object_id, version_number, payload, checksum, change_summary, created_by) VALUES
('a1b2c3d4-0003-0003-0003-000000000003', 1,
 '{"active":true,"criteriaItems":[{"field":"Lead.LeadSource","operation":"equals","value":"Web"}],"description":"Auto-assign web leads to inside sales queue","name":"Lead.AutoAssign","triggerType":"onCreateOnly","workflowActions":[{"assignedTo":"Inside Sales Queue","assignedToType":"queue","type":"FieldUpdate"}]}',
 'seed-checksum-wf-v1', 'Initial auto-assignment rule for web leads', 'devuser'),

('a1b2c3d4-0003-0003-0003-000000000003', 2,
 '{"active":true,"criteriaItems":[{"field":"Lead.LeadSource","operation":"equals","value":"Web"},{"field":"Lead.LeadSource","operation":"equals","value":"Phone Inquiry"}],"description":"Auto-assign web and phone leads to inside sales queue","name":"Lead.AutoAssign","triggerType":"onCreateOrTriggeringUpdate","workflowActions":[{"assignedTo":"Inside Sales Queue","assignedToType":"queue","type":"FieldUpdate"}]}',
 'seed-checksum-wf-v2', 'Expand rule to Phone Inquiry source; update trigger to onCreateOrTriggeringUpdate', 'devuser'),

('a1b2c3d4-0003-0003-0003-000000000003', 3,
 '{"active":true,"criteriaItems":[{"field":"Lead.LeadSource","operation":"equals","value":"Web"},{"field":"Lead.LeadSource","operation":"equals","value":"Phone Inquiry"},{"field":"Lead.Rating","operation":"equals","value":"Hot"}],"description":"Auto-assign high-priority and inbound leads","name":"Lead.AutoAssign","triggerType":"onCreateOrTriggeringUpdate","workflowActions":[{"assignedTo":"Inside Sales Queue","assignedToType":"queue","notifyAssignee":true,"type":"FieldUpdate"}]}',
 'seed-checksum-wf-v3', 'Add Hot rating criterion; enable assignee notification', 'admin'),

('a1b2c3d4-0003-0003-0003-000000000003', 4,
 '{"active":false,"criteriaItems":[{"field":"Lead.LeadSource","operation":"equals","value":"Web"},{"field":"Lead.LeadSource","operation":"equals","value":"Phone Inquiry"},{"field":"Lead.Rating","operation":"equals","value":"Hot"}],"description":"DEACTIVATED — pending review of assignment logic","name":"Lead.AutoAssign","triggerType":"onCreateOrTriggeringUpdate","workflowActions":[{"assignedTo":"Inside Sales Queue","assignedToType":"queue","notifyAssignee":true,"type":"FieldUpdate"}]}',
 'seed-checksum-wf-v4', 'Deactivate rule pending assignment logic review', 'admin');
