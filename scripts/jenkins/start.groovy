import jenkins.model.Jenkins
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition

def server = Jenkins.get()
def home = server.rootDir
def job = server.createProject(WorkflowJob, 'portal')
def script = new File(home, 'workspace/portal/Jenkinsfile').getText('UTF-8')
job.definition = new CpsFlowDefinition(script, true)
job.save()
def future = job.scheduleBuild2(0)
Thread.start {
    def result = 'FAILURE'
    try {
        def build = future.get()
        new File(home, 'console.log').withOutputStream { stream -> build.writeWholeLogTo(stream) }
        result = build.result.toString()
    } catch (Exception e) {
        new File(home, 'console.log').text = e.toString()
    } finally {
        new File(home, 'result').text = result + '\n'
    }
}
