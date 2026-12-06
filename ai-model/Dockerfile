FROM public.ecr.aws/lambda/python:3.12 AS requirements
RUN pip install --no-cache-dir poetry==2.5.1 poetry-plugin-export==1.10.0
COPY pyproject.toml poetry.lock ./
RUN poetry export --only main -o /requirements.txt \
    && poetry export --only main,dev -o /requirements-dev.txt

FROM public.ecr.aws/lambda/python:3.12 AS model
COPY --from=requirements /requirements-dev.txt ./
RUN pip install --no-cache-dir -r requirements-dev.txt
COPY src/ src/
COPY research/ research/
ENV PYTHONPATH=/var/task/src
RUN cd research && python main.py --export \
    && cd .. && python -m ai_model train \
        --input research/input/generated/training_windows.csv \
        --model /model/model.joblib

FROM public.ecr.aws/lambda/python:3.12
COPY --from=requirements /requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt && rm requirements.txt
COPY src/ai_model/ ${LAMBDA_TASK_ROOT}/ai_model/
COPY --from=model /model/model.joblib /opt/model/model.joblib
ENV MODEL_PATH=/opt/model/model.joblib
CMD ["ai_model.lambda_function.handler"]
