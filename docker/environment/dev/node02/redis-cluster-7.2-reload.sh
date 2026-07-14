#!/bin/bash

bash ./redis-cluster-7.2-docker-compose.sh down && bash ./redis-cluster-7.2-docker-compose.sh up -d && bash ./redis-cluster-7.2-docker-compose.sh logs -f --tail 100
