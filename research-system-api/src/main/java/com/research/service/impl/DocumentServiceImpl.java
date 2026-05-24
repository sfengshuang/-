package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.Document;
import com.research.mapper.DocumentMapper;
import com.research.service.DocumentService;
import org.springframework.stereotype.Service;

@Service
public class DocumentServiceImpl extends ServiceImpl<DocumentMapper, Document> implements DocumentService {
}
