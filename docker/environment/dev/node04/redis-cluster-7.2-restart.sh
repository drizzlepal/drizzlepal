#!/bin/bash

bash ./redis-cluster-7.2-docker-compose.sh config
bash ./redis-cluster-7.2-docker-compose.sh restart && bash ./redis-cluster-7.2-docker-compose.sh logs -f --tail 100
