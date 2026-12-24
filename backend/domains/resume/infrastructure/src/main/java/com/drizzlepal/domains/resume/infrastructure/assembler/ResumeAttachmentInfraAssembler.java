package com.drizzlepal.domains.resume.infrastructure.assembler;

import com.drizzlepal.domains.resume.domain.model.enums.ResumeAttachmentKindDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeAttachmentInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 简历附件基础设施组装器：DO 与领域对象互转。 */
public class ResumeAttachmentInfraAssembler implements InfrastructureAssembler {

    /** 无状态组装器，供 Spring 实例化。 */
    public ResumeAttachmentInfraAssembler() {
    }

    /** 领域对象 → DO。 */
    public ResumeAttachmentInfraDataObj toDataObj(ResumeAttachmentDomainValueObj domain) {
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        dataObj.setId(domain.getId());
        dataObj.setResumeId(domain.getResumeId());
        dataObj.setObjectKey(domain.getObjectKey());
        dataObj.setFileName(domain.getFileName());
        dataObj.setMimeType(domain.getMimeType());
        dataObj.setSizeBytes(domain.getSizeBytes());
        dataObj.setKind(domain.getKind().getCode());
        dataObj.setPdfAttachmentId(domain.getPdfAttachmentId());
        dataObj.setCreatedAt(domain.getCreatedAt());
        dataObj.setArchived(domain.getArchived());
        dataObj.setArchivedAt(domain.getArchivedAt());
        dataObj.setPurgeAt(domain.getPurgeAt());
        return dataObj;
    }

    /** DO → 领域对象。 */
    public ResumeAttachmentDomainValueObj toDomain(ResumeAttachmentInfraDataObj dataObj) {
        return new ResumeAttachmentDomainValueObj(
                dataObj.getId(),
                dataObj.getResumeId(),
                dataObj.getObjectKey(),
                dataObj.getFileName(),
                dataObj.getMimeType(),
                dataObj.getSizeBytes(),
                ResumeAttachmentKindDomainEnum.valueOf(dataObj.getKind()),
                dataObj.getPdfAttachmentId(),
                dataObj.getCreatedAt(),
                dataObj.getArchived(),
                dataObj.getArchivedAt(),
                dataObj.getPurgeAt());
    }

}